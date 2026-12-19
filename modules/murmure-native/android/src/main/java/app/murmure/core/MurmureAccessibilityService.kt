package app.murmure.core

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import android.widget.Toast

/**
 * Service d'accessibilité Murmure : suit le champ actif, affiche la bulle,
 * enregistre, transcrit localement et insère le texte.
 * Ne journalise jamais le texte dicté ni le contenu des champs.
 */
class MurmureAccessibilityService : AccessibilityService() {
  companion object {
    private const val TAG = "MurmureService"
    private const val CHANNEL_ID = "murmure_recording"
    private const val NOTIF_ID = 4201
    private const val HIDE_DEBOUNCE_MS = 150L
    private const val TAP_DEBOUNCE_MS = 300L
    private const val ERROR_DURATION_MS = 1500L
    private const val MIN_DURATION_SEC = 0.4
    /** Durée maximale d'une dictée avec le moteur Android. */
    private const val GOOGLE_MAX_MS = 5 * 60 * 1000L
  }

  private val handler = Handler(Looper.getMainLooper())
  private lateinit var prefs: MurmurePrefs
  private var overlay: BubbleOverlay? = null
  private var recorder: AudioRecorder? = null
  private var state = BubbleState.IDLE
  private var targetNode: AccessibilityNodeInfo? = null
  private var targetPackage: String? = null
  private var lastTapAt = 0L
  private var preloaded = false
  private var inForeground = false
  private val transcriptionGuard = TranscriptionGuard()
  private var googleSession: GoogleLocalSession? = null
  private var activeEngine: DictationEngine? = null
  private var recordStartedAt = 0L
  private val googleLimitRunnable = Runnable { if (state == BubbleState.RECORDING) stopAndTranscribe() }

  private val hideRunnable = Runnable { overlay?.hide() }
  private val errorResetRunnable = Runnable { setState(BubbleState.IDLE) }

  private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
    when (key) {
      MurmurePrefs.KEY_MODEL_ID, MurmurePrefs.KEY_ENGINE -> {
        WhisperEngine.release()
        preloaded = false
      }
      MurmurePrefs.KEY_BUBBLE_ENABLED -> handler.post { recompute() }
    }
  }

  // region Cycle de vie

  override fun onServiceConnected() {
    super.onServiceConnected()
    prefs = MurmurePrefs(this)
    prefs.prefs.registerOnSharedPreferenceChangeListener(prefsListener)
    transcriptionGuard.reopen()
    createNotificationChannel()
    overlay = BubbleOverlay(this, prefs, onTap = ::onBubbleTap, onLongPress = ::onBubbleLongPress)
    recorder = AudioRecorder(onLimitReached = { if (state == BubbleState.RECORDING) stopAndTranscribe() })
    MurmureNativeModule.notifyServiceStatusChanged()
    Log.i(TAG, "service connected")
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    if (event == null || !::prefs.isInitialized) return
    recompute()
  }

  override fun onInterrupt() {
    // N'importe quelle app peut déclencher onInterrupt via AccessibilityManager.interrupt() :
    // on n'interrompt donc pas la dictée. Le nettoyage complet se fait dans onUnbind/onDestroy.
  }

  override fun onUnbind(intent: android.content.Intent?): Boolean {
    teardown()
    MurmureNativeModule.notifyServiceStatusChanged()
    return super.onUnbind(intent)
  }

  override fun onDestroy() {
    teardown()
    if (::prefs.isInitialized) prefs.prefs.unregisterOnSharedPreferenceChangeListener(prefsListener)
    super.onDestroy()
  }

  override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    overlay?.onConfigurationChanged()
  }

  override fun onTrimMemory(level: Int) {
    super.onTrimMemory(level)
    @Suppress("DEPRECATION")
    val critical = level == TRIM_MEMORY_RUNNING_CRITICAL || level >= TRIM_MEMORY_COMPLETE
    if (critical && state == BubbleState.IDLE) WhisperEngine.release()
  }

  private fun cleanup() {
    // Toute transcription en file ou en cours sera ignorée à son retour (A4).
    transcriptionGuard.invalidate()
    handler.removeCallbacksAndMessages(null)
    recorder?.cancel()
    googleSession?.cancel()
    googleSession = null
    activeEngine = null
    stopForegroundSafe()
    overlay?.hide()
    state = BubbleState.IDLE
    overlay?.setState(BubbleState.IDLE)
    targetNode = null
    targetPackage = null
    WhisperEngine.release()
    preloaded = false
  }

  /** Service désactivé / détruit : nettoyage puis abandon définitif de la bulle et du micro. */
  private fun teardown() {
    cleanup()
    transcriptionGuard.shutdown()
    overlay = null
    recorder = null
  }

  // endregion

  // region Visibilité

  private fun recompute() {
    val bubble = overlay ?: return
    val busy = state == BubbleState.RECORDING || state == BubbleState.TRANSCRIBING

    var imeTop: Int? = null
    val imeVisible = try {
      windows.any { w ->
        val isIme = w.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD
        if (isIme) {
          val r = Rect()
          w.getBoundsInScreen(r)
          imeTop = r.top
        }
        isIme
      }
    } catch (e: Exception) {
      false
    }

    val focusedNode = try {
      findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
    } catch (e: Exception) {
      null
    }
    val focused = focusedNode?.let { fieldInfoOf(it, withText = false) }
    when (TargetPolicy.decide(focused, packageName, busy)) {
      TargetUpdate.REMEMBER -> {
        targetNode = focusedNode
        targetPackage = focused?.packageName
      }
      // Focus sur un élément non éditable, sensible, dans Murmure ou nulle part : la cible est oubliée,
      // l'insertion cherchera le focus au moment voulu (ou passera par le presse-papiers).
      TargetUpdate.FORGET -> {
        targetNode = null
        targetPackage = null
      }
      TargetUpdate.KEEP -> Unit
    }

    val keyguard = (getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)?.isKeyguardLocked == true
    val visible = BubbleVisibility.decide(
      VisibilityInput(
        bubbleEnabled = prefs.bubbleEnabled,
        modelReady = currentEngine() != null,
        keyguardLocked = keyguard,
        imeVisible = imeVisible,
        focused = focused,
        ownPackage = packageName,
        busy = busy
      )
    )

    if (visible) {
      handler.removeCallbacks(hideRunnable)
      val wasShown = bubble.isShown
      bubble.show()
      if (!busy && (!wasShown || imeTop != null)) bubble.placeAboveKeyboard(imeTop)
      if (!preloaded && currentEngine() == DictationEngine.WHISPER) {
        preloaded = true
        WhisperEngine.preload(this)
      }
    } else {
      handler.removeCallbacks(hideRunnable)
      handler.postDelayed(hideRunnable, HIDE_DEBOUNCE_MS)
    }
  }

  private fun isModelReady(): Boolean {
    val spec = ModelCatalog.byId(prefs.modelId) ?: return false
    return ModelManager.isInstalled(this, spec)
  }

  /** Moteur utilisé pour la prochaine dictée : le plus rapide disponible en mode automatique. */
  private fun currentEngine(): DictationEngine? =
    SegmentText.choose(prefs.engine, GoogleLocalEngine.isAvailable(this), isModelReady())

  // endregion

  // region Machine d'états

  private fun setState(newState: BubbleState) {
    state = newState
    overlay?.setState(newState)
    if (newState == BubbleState.IDLE) recompute()
  }

  /** [messageRes] = 0 : bulle en erreur sans message (déjà affiché). */
  private fun showError(messageRes: Int) {
    if (messageRes != 0) toast(messageRes)
    handler.removeCallbacks(errorResetRunnable)
    state = BubbleState.ERROR
    overlay?.setState(BubbleState.ERROR)
    handler.postDelayed(errorResetRunnable, ERROR_DURATION_MS)
  }

  private fun onBubbleTap() {
    val now = SystemClock.elapsedRealtime()
    if (now - lastTapAt < TAP_DEBOUNCE_MS) return
    lastTapAt = now
    when (state) {
      BubbleState.IDLE, BubbleState.ERROR -> startRecording()
      BubbleState.RECORDING -> stopAndTranscribe()
      BubbleState.TRANSCRIBING -> cancelTranscription()
    }
  }

  /** Carré stop pendant le chargement / la transcription : on abandonne, rien n'est inséré. */
  private fun cancelTranscription() {
    if (state != BubbleState.TRANSCRIBING) return
    transcriptionGuard.invalidate()
    if (activeEngine == DictationEngine.GOOGLE_LOCAL) {
      googleSession?.cancel()
      googleSession = null
      activeEngine = null
      stopForegroundSafe()
    } else {
      WhisperEngine.cancelAll()
    }
    overlay?.haptic()
    toast(R.string.murmure_toast_cancelled)
    setState(BubbleState.IDLE)
  }

  private fun onBubbleLongPress() {
    if (state == BubbleState.TRANSCRIBING) {
      cancelTranscription()
      return
    }
    if (state != BubbleState.RECORDING) return
    recorder?.cancel()
    googleSession?.cancel()
    googleSession = null
    handler.removeCallbacks(googleLimitRunnable)
    stopForegroundSafe()
    toast(R.string.murmure_toast_cancelled)
    setState(BubbleState.IDLE)
  }

  private fun startRecording() {
    handler.removeCallbacks(errorResetRunnable)
    val engine = currentEngine()
    if (engine == null) {
      toast(if (prefs.engine == "google") R.string.murmure_toast_fast_unavailable else R.string.murmure_toast_model_missing)
      openApp("model")
      return
    }
    if (!PermissionChecker.hasMicrophone(this)) {
      toast(R.string.murmure_toast_mic_denied)
      openApp("onboarding")
      return
    }
    startForegroundSafe()
    if (engine == DictationEngine.GOOGLE_LOCAL && startGoogle()) return
    startWhisperRecording()
  }

  private fun startWhisperRecording() {
    activeEngine = DictationEngine.WHISPER
    val started = recorder?.start() == true
    if (!started) {
      activeEngine = null
      stopForegroundSafe()
      showError(R.string.murmure_toast_mic_failed)
      return
    }
    overlay?.haptic()
    setState(BubbleState.RECORDING)
  }

  // region Moteur Android (sur l'appareil)

  private fun startGoogle(): Boolean {
    val session = GoogleLocalSession(
      this,
      SegmentText.languageTag(prefs.language, java.util.Locale.getDefault().language),
      googleListener
    )
    if (!session.start()) return false
    googleSession = session
    activeEngine = DictationEngine.GOOGLE_LOCAL
    recordStartedAt = SystemClock.elapsedRealtime()
    handler.postDelayed(googleLimitRunnable, GOOGLE_MAX_MS)
    overlay?.haptic()
    setState(BubbleState.RECORDING)
    return true
  }

  private val googleListener = object : GoogleLocalSession.Listener {
    override fun onFinished(text: String) {
      if (activeEngine != DictationEngine.GOOGLE_LOCAL) return
      googleSession = null
      activeEngine = null
      handler.removeCallbacks(googleLimitRunnable)
      stopForegroundSafe()
      val duration = (SystemClock.elapsedRealtime() - recordStartedAt) / 1000.0
      val language = if (prefs.language == "auto") null else prefs.language
      onTranscribed(Transcription(text, language, "android-local"), duration, targetNode, targetPackage)
    }

    override fun onFailed(errorCode: Int) {
      if (activeEngine != DictationEngine.GOOGLE_LOCAL) return
      googleSession = null
      activeEngine = null
      handler.removeCallbacks(googleLimitRunnable)
      // En mode automatique, Whisper prend le relais s'il est installé (le micro reste actif).
      if (prefs.engine == "auto" && isModelReady()) {
        startWhisperRecording()
        return
      }
      stopForegroundSafe()
      if (errorCode in GoogleLocalSession.LANGUAGE_ERRORS) {
        toast(R.string.murmure_toast_lang_pack)
        showError(0)
      } else {
        toastText(getString(R.string.murmure_toast_fast_failed, errorCode))
        showError(0)
      }
    }
  }

  // endregion

  private fun stopAndTranscribe() {
    if (activeEngine == DictationEngine.GOOGLE_LOCAL) {
      handler.removeCallbacks(googleLimitRunnable)
      overlay?.haptic()
      setState(BubbleState.TRANSCRIBING)
      googleSession?.stop()
      return
    }
    activeEngine = null
    val samples = recorder?.stop() ?: FloatArray(0)
    stopForegroundSafe()
    val duration = AudioUtils.durationSec(samples.size)
    if (duration < MIN_DURATION_SEC) {
      setState(BubbleState.IDLE)
      return
    }
    if (AudioUtils.isSilenced(samples)) {
      showError(R.string.murmure_toast_mic_silenced)
      return
    }
    overlay?.haptic()
    setState(BubbleState.TRANSCRIBING)
    val target = targetNode
    val origin = targetPackage
    val token = transcriptionGuard.begin()
    WhisperEngine.transcribe(this, samples, prefs.language) { result ->
      // Service désactivé ou dictée annulée entre-temps : rien à insérer ni à historiser.
      if (!transcriptionGuard.isCurrent(token)) return@transcribe
      result.fold(
        onSuccess = { t -> onTranscribed(t, duration, target, origin) },
        onFailure = { showError(R.string.murmure_toast_transcription_failed) }
      )
    }
  }

  private fun onTranscribed(t: Transcription, duration: Double, target: AccessibilityNodeInfo?, origin: String?) {
    val text = TextCleanup.clean(t.raw)
    if (text.isEmpty()) {
      toast(R.string.murmure_toast_nothing_heard)
      setState(BubbleState.IDLE)
      return
    }
    val outcome = try {
      TextInserter.insert(this, target, text, origin)
    } catch (e: Exception) {
      Log.w(TAG, "insert failed: ${e.javaClass.simpleName}")
      TextInserter.copyToClipboard(this, text)
      toast(R.string.murmure_toast_copied)
      InsertOutcome.CLIPBOARD_ONLY
    }
    try {
      HistoryStore.add(this, HistoryItem.create(text, t.raw.trim(), duration, t.language, origin, outcome, t.modelId))
      MurmureNativeModule.emitHistoryChanged()
    } catch (e: Exception) {
      Log.w(TAG, "history write failed: ${e.javaClass.simpleName}")
    }
    setState(BubbleState.IDLE)
  }

  // endregion

  // region Premier plan (micro)

  private fun createNotificationChannel() {
    // minSdk 26 : garde conservée par robustesse (lint NewApi en erreur).
    if (Build.VERSION.SDK_INT < 26) return
    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    val channel = NotificationChannel(CHANNEL_ID, getString(R.string.murmure_notification_channel), NotificationManager.IMPORTANCE_LOW)
    channel.setShowBadge(false)
    nm.createNotificationChannel(channel)
  }

  private fun notificationBuilder(): Notification.Builder =
    if (Build.VERSION.SDK_INT >= 26) {
      Notification.Builder(this, CHANNEL_ID)
    } else {
      @Suppress("DEPRECATION")
      Notification.Builder(this)
    }

  private fun buildNotification(): Notification =
    notificationBuilder()
      .setSmallIcon(R.drawable.murmure_notification_icon)
      .setContentTitle(getString(R.string.murmure_notification_title))
      .setContentText(getString(R.string.murmure_notification_text))
      .setOngoing(true)
      .setCategory(Notification.CATEGORY_SERVICE)
      .build()

  private fun startForegroundSafe() {
    try {
      // FOREGROUND_SERVICE_TYPE_MICROPHONE est API 30 ; avant, aucun type n'est exigé pour le micro.
      if (Build.VERSION.SDK_INT >= 30) {
        startForeground(NOTIF_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
      } else {
        startForeground(NOTIF_ID, buildNotification())
      }
      inForeground = true
    } catch (e: Exception) {
      // ForegroundServiceStartNotAllowedException (API 31+) / SecurityException : on continue sans FGS.
      Log.w(TAG, "startForeground refused: ${e.javaClass.simpleName}")
      inForeground = false
    }
  }

  private fun stopForegroundSafe() {
    if (!inForeground) return
    try {
      stopForeground(STOP_FOREGROUND_REMOVE)
    } catch (e: Exception) {
      Log.w(TAG, "stopForeground failed: ${e.javaClass.simpleName}")
    }
    inForeground = false
  }

  // endregion

  private fun openApp(route: String) {
    try {
      PermissionChecker.openAppIntent(this, route)?.let { startActivity(it) }
    } catch (e: Exception) {
      Log.w(TAG, "cannot open app: ${e.javaClass.simpleName}")
    }
  }

  private fun toast(resId: Int) {
    Toast.makeText(this, resId, Toast.LENGTH_LONG).show()
  }

  private fun toastText(text: String) {
    Toast.makeText(this, text, Toast.LENGTH_LONG).show()
  }
}
