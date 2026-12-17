package app.murmure.core

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import java.util.Locale

/** Moteur de dictée choisi pour une session. */
enum class DictationEngine { GOOGLE_LOCAL, WHISPER }

/** Assemblage des segments reconnus et choix du moteur (logique pure). */
object SegmentText {
  private val SENTENCE_END = setOf('.', '!', '?', '…')

  /** Ajoute [segment] à [previous] : espace entre les deux, majuscule en début de phrase. */
  fun append(previous: String, segment: String): String {
    val seg = segment.trim()
    if (seg.isEmpty()) return previous
    if (previous.isBlank()) return capitalize(seg)
    val last = previous.trimEnd().last()
    val next = if (last in SENTENCE_END) capitalize(seg) else seg
    return previous.trimEnd() + " " + next
  }

  /** Texte affiché en direct : segments validés + segment en cours. */
  fun live(committed: String, partial: String): String = append(committed, partial)

  /** Dernière partie du texte, pour l'aperçu en direct. */
  fun tail(text: String, max: Int): String {
    if (text.length <= max) return text
    val cut = text.substring(text.length - max)
    val space = cut.indexOf(' ')
    val clean = if (space in 1 until 24) cut.substring(space + 1) else cut
    return "…$clean"
  }

  private fun capitalize(s: String): String =
    s.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }

  /** Étiquette de langue BCP-47 pour le moteur Android. */
  fun languageTag(setting: String, deviceLanguage: String): String = when (setting) {
    "fr" -> "fr-FR"
    "en" -> "en-US"
    else -> if (deviceLanguage.lowercase().startsWith("en")) "en-US" else "fr-FR"
  }

  /** Choix du moteur. null : aucun moteur utilisable. */
  fun choose(setting: String, googleAvailable: Boolean, whisperReady: Boolean): DictationEngine? = when (setting) {
    "google" -> if (googleAvailable) DictationEngine.GOOGLE_LOCAL else null
    "whisper" -> if (whisperReady) DictationEngine.WHISPER else null
    else -> when {
      googleAvailable -> DictationEngine.GOOGLE_LOCAL
      whisperReady -> DictationEngine.WHISPER
      else -> null
    }
  }
}

/**
 * Reconnaissance vocale Android **forcée sur l'appareil** (createOnDeviceSpeechRecognizer, Android 12+).
 * Jamais de repli vers la reconnaissance en ligne : si le mode local manque, la session échoue.
 */
object GoogleLocalEngine {
  fun isAvailable(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < 31) return false
    return try {
      SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
    } catch (e: Exception) {
      false
    }
  }
}

/**
 * Une dictée avec le moteur local Android. Le moteur s'arrête de lui-même après un silence :
 * on relance l'écoute aussitôt, jusqu'à ce que l'utilisateur touche la bulle.
 * À utiliser depuis le thread principal uniquement.
 */
class GoogleLocalSession(
  private val context: Context,
  private val languageTag: String,
  private val listener: Listener
) {
  interface Listener {
    /** Texte complet entendu jusqu'ici (affichage en direct). */
    fun onLiveText(text: String)
    /** Dictée terminée : texte final (éventuellement vide). */
    fun onFinished(text: String)
    /** Échec avant d'avoir entendu quoi que ce soit. */
    fun onFailed(errorCode: Int)
  }

  companion object {
    private const val TAG = "MurmureGoogle"
    private const val FINISH_TIMEOUT_MS = 2500L
    private const val RESTART_DELAY_MS = 40L
    private const val MAX_QUICK_FAILURES = 4
    private const val QUICK_FAILURE_MS = 600L

    /** Erreurs « pas de parole » : on relance simplement l'écoute. */
    private val SILENCE_ERRORS = setOf(SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
    /** ERROR_LANGUAGE_NOT_SUPPORTED (12), ERROR_LANGUAGE_UNAVAILABLE (13). */
    val LANGUAGE_ERRORS = setOf(12, 13)
  }

  private val handler = Handler(Looper.getMainLooper())
  private var recognizer: SpeechRecognizer? = null
  private var committed = ""
  private var partial = ""
  private var stopping = false
  private var closed = false
  private var listenStartedAt = 0L
  private var quickFailures = 0

  private val finishRunnable = Runnable { finish() }
  private val restartRunnable = Runnable { listen() }

  private val hasText: Boolean get() = committed.isNotBlank() || partial.isNotBlank()

  fun start(): Boolean {
    if (Build.VERSION.SDK_INT < 31 || !GoogleLocalEngine.isAvailable(context)) return false
    val r = try {
      SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
    } catch (e: Exception) {
      Log.w(TAG, "create failed: ${e.javaClass.simpleName}")
      null
    } ?: return false
    recognizer = r
    r.setRecognitionListener(recognitionListener)
    listen()
    return true
  }

  /** Fin demandée par l'utilisateur : on attend le dernier résultat (au plus 2,5 s). */
  fun stop() {
    if (closed || stopping) return
    stopping = true
    handler.removeCallbacks(restartRunnable)
    try {
      recognizer?.stopListening()
    } catch (e: Exception) {
      finish()
      return
    }
    handler.postDelayed(finishRunnable, FINISH_TIMEOUT_MS)
  }

  fun cancel() {
    if (closed) return
    closed = true
    release()
  }

  /** Demande à Android de télécharger le pack de langue hors ligne (Android 13+). */
  private fun requestLanguageDownload() {
    if (Build.VERSION.SDK_INT < 33) return
    try {
      recognizer?.triggerModelDownload(buildIntent())
    } catch (e: Exception) {
      Log.w(TAG, "model download not triggered: ${e.javaClass.simpleName}")
    }
  }

  private fun buildIntent(): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
    // Coupe moins vite pendant les pauses (valeurs indicatives, parfois ignorées par le moteur).
    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)
    if (Build.VERSION.SDK_INT >= 33) {
      // Ponctuation et majuscules automatiques.
      putExtra(RecognizerIntent.EXTRA_ENABLE_FORMATTING, RecognizerIntent.FORMATTING_OPTIMIZE_QUALITY)
    }
  }

  private fun listen() {
    if (closed || stopping) return
    listenStartedAt = System.currentTimeMillis()
    try {
      recognizer?.startListening(buildIntent())
    } catch (e: Exception) {
      Log.w(TAG, "startListening failed: ${e.javaClass.simpleName}")
      fail(SpeechRecognizer.ERROR_CLIENT)
    }
  }

  private fun commitPartial() {
    if (partial.isNotBlank()) committed = SegmentText.append(committed, partial)
    partial = ""
  }

  private fun publishLive() {
    if (!closed) listener.onLiveText(SegmentText.live(committed, partial))
  }

  private fun finish() {
    if (closed) return
    closed = true
    commitPartial()
    val text = committed
    release()
    listener.onFinished(text)
  }

  private fun fail(code: Int) {
    if (closed) return
    if (hasText) {
      // Du texte a déjà été entendu : on le garde plutôt que de tout perdre.
      finish()
      return
    }
    if (code in LANGUAGE_ERRORS) requestLanguageDownload()
    closed = true
    release()
    listener.onFailed(code)
  }

  private fun release() {
    handler.removeCallbacks(finishRunnable)
    handler.removeCallbacks(restartRunnable)
    try {
      recognizer?.destroy()
    } catch (e: Exception) {
      // déjà détruit
    }
    recognizer = null
  }

  private fun firstResult(bundle: Bundle?): String =
    bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()

  private val recognitionListener = object : RecognitionListener {
    override fun onReadyForSpeech(params: Bundle?) = Unit
    override fun onBeginningOfSpeech() {
      quickFailures = 0
    }
    override fun onRmsChanged(rmsdB: Float) = Unit
    override fun onBufferReceived(buffer: ByteArray?) = Unit
    override fun onEndOfSpeech() = Unit
    override fun onEvent(eventType: Int, params: Bundle?) = Unit

    override fun onPartialResults(partialResults: Bundle?) {
      if (closed) return
      val text = firstResult(partialResults)
      if (text.isNotEmpty()) {
        partial = text
        publishLive()
      }
    }

    override fun onResults(results: Bundle?) {
      if (closed) return
      val text = firstResult(results)
      if (text.isNotEmpty()) partial = text
      commitPartial()
      publishLive()
      if (stopping) finish() else handler.postDelayed(restartRunnable, RESTART_DELAY_MS)
    }

    override fun onError(error: Int) {
      if (closed) return
      if (stopping) {
        finish()
        return
      }
      if (error in SILENCE_ERRORS || error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
        commitPartial()
        val quick = System.currentTimeMillis() - listenStartedAt < QUICK_FAILURE_MS
        quickFailures = if (quick) quickFailures + 1 else 0
        if (quickFailures >= MAX_QUICK_FAILURES) {
          fail(error)
          return
        }
        handler.postDelayed(restartRunnable, RESTART_DELAY_MS * (1 + quickFailures))
        return
      }
      Log.w(TAG, "recognition error $error")
      fail(error)
    }
  }
}
