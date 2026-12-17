package app.murmure.core

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import kotlin.math.roundToInt

/**
 * Aperçu du texte entendu, affiché au-dessus de la bulle pendant la dictée.
 * Ni focusable ni touchable : il ne gêne ni le clavier ni l'app en dessous.
 */
class LivePreview(private val context: Context) {
  companion object {
    private const val MARGIN_DP = 12
    private const val GAP_DP = 8
    private const val MAX_CHARS = 220
  }

  private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
  private val density = context.resources.displayMetrics.density
  private val marginPx = (MARGIN_DP * density).roundToInt()
  private val gapPx = (GAP_DP * density).roundToInt()

  private val view = TextView(context).apply {
    setTextColor(Color.WHITE)
    setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
    maxLines = 4
    val padH = (14 * density).roundToInt()
    val padV = (10 * density).roundToInt()
    setPadding(padH, padV, padH, padV)
    background = GradientDrawable().apply {
      cornerRadius = 16 * density
      setColor(0xE6202124.toInt())
    }
    importantForAccessibility = TextView.IMPORTANT_FOR_ACCESSIBILITY_NO
  }

  private val params = WindowManager.LayoutParams(
    WindowManager.LayoutParams.MATCH_PARENT,
    WindowManager.LayoutParams.WRAP_CONTENT,
    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
      WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
      WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
    PixelFormat.TRANSLUCENT
  ).apply {
    gravity = Gravity.TOP or Gravity.START
    horizontalMargin = 0f
  }

  private var attached = false

  /** Affiche [text] (ou [placeholder] si vide) au-dessus de la bulle placée en [bubbleY]. */
  fun show(text: String, placeholder: String, bubbleY: Int, bubbleSize: Int) {
    view.text = if (text.isBlank()) placeholder else SegmentText.tail(text, MAX_CHARS)
    view.alpha = if (text.isBlank()) 0.75f else 1f
    val metrics = context.resources.displayMetrics
    params.width = metrics.widthPixels - 2 * marginPx
    params.x = marginPx
    // Hauteur réelle du texte : au-dessus de la bulle si la place suffit, sinon en dessous.
    view.measure(
      View.MeasureSpec.makeMeasureSpec(params.width, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
    )
    val height = view.measuredHeight
    params.y = if (bubbleY - gapPx - height > marginPx) {
      bubbleY - gapPx - height
    } else {
      bubbleY + bubbleSize + gapPx
    }
    try {
      if (attached) {
        wm.updateViewLayout(view, params)
      } else {
        wm.addView(view, params)
        attached = true
      }
    } catch (e: Exception) {
      attached = false
    }
  }

  fun hide() {
    if (!attached) return
    try {
      wm.removeView(view)
    } catch (e: Exception) {
      // déjà retirée
    }
    attached = false
  }
}
