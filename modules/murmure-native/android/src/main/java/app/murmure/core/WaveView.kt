package app.murmure.core

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * L'onde du logo, qui bouge pendant l'écoute. Deux tracés comme sur l'icône :
 * l'onde blanche et son écho plus pâle. Son amplitude suit la voix ([VoiceLevel]).
 * Elle est dessinée derrière le carré stop, dans le disque de la bulle.
 */
class WaveView(context: Context) : View(context) {
  private val density = context.resources.displayMetrics.density
  private val main = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    strokeWidth = 1.8f * density
    strokeCap = Paint.Cap.ROUND
    strokeJoin = Paint.Join.ROUND
    color = 0x8CFFFFFF.toInt()
  }
  private val echo = Paint(main).apply { color = 0x45FFFFFF }
  private val clip = Path()
  private val path = Path()
  private var phase = 0f
  private var level = 0f

  private val ticker = ValueAnimator.ofFloat(0f, 1f).apply {
    duration = 1100
    repeatCount = ValueAnimator.INFINITE
    interpolator = LinearInterpolator()
    addUpdateListener {
      phase = (it.animatedValue as Float) * 2f * PI.toFloat()
      // Lissage : l'onde monte vite avec la voix et redescend doucement.
      val target = VoiceLevel.value
      level += (target - level) * (if (target > level) 0.35f else 0.08f)
      invalidate()
    }
  }

  fun start() {
    VoiceLevel.reset()
    level = 0f
    visibility = VISIBLE
    if (!ticker.isStarted) ticker.start()
  }

  fun stop() {
    ticker.cancel()
    visibility = GONE
  }

  override fun onDetachedFromWindow() {
    ticker.cancel()
    super.onDetachedFromWindow()
  }

  override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
    clip.reset()
    clip.addCircle(w / 2f, h / 2f, minOf(w, h) / 2f, Path.Direction.CW)
  }

  override fun onDraw(canvas: Canvas) {
    val w = width.toFloat()
    val h = height.toFloat()
    if (w <= 0f || h <= 0f) return
    canvas.save()
    canvas.clipPath(clip)
    // Même au silence, l'onde respire un peu : on voit que Murmure écoute.
    val amp = h * (0.16f + 0.26f * level)
    drawWave(canvas, w, h, amp, phase + 0.9f, echo)
    drawWave(canvas, w, h, amp * 0.85f + h * 0.02f, phase, main)
    canvas.restore()
  }

  private fun drawWave(canvas: Canvas, w: Float, h: Float, amp: Float, shift: Float, paint: Paint) {
    path.reset()
    val steps = 48
    for (i in 0..steps) {
      val t = i / steps.toFloat()
      // Enveloppe en cloche : l'onde est haute au centre et s'aplatit sur les bords, comme le logo.
      val envelope = exp(-((t - 0.5f) / 0.30f).let { it * it })
      val y = h / 2f - amp * envelope * sin(t * 3.4f * 2f * PI.toFloat() - shift)
      val x = t * w
      if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    canvas.drawPath(path, paint)
  }
}
