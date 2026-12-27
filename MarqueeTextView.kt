package com.example.ihsgnewsticker

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.SystemClock
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View

class MarqueeTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private var tickerText: String = "Memuat berita trending & harga IHSG..."
    private var textWidth: Float = 0f
    private var scrollOffset: Float = 0f
    private var speedPxPerSec: Float = 90f
    private var lastFrameMs: Long = 0L
    private var verticalMode: Boolean = false
    private var isScrolling: Boolean = true

    init {
        setTextSizeSp(13)
        setBackgroundColor(Color.argb(165, 0, 0, 0))
    }

    fun setTickerText(text: String) {
        tickerText = if (text.isBlank()) " " else text
        textWidth = paint.measureText(tickerText)
        invalidate()
    }

    fun setTextColorInt(color: Int) {
        paint.color = color
        invalidate()
    }

    fun setTextSizeSp(sp: Int) {
        paint.textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            sp.toFloat(),
            resources.displayMetrics
        )
        textWidth = paint.measureText(tickerText)
        invalidate()
    }

    fun setSpeedPxPerSec(pxPerSec: Int) {
        speedPxPerSec = pxPerSec.coerceAtLeast(20).toFloat()
    }

    fun setVerticalMode(vertical: Boolean) {
        verticalMode = vertical
        scrollOffset = 0f
        invalidate()
    }

    fun setScrolling(active: Boolean) {
        isScrolling = active
        if (active) {
            lastFrameMs = SystemClock.uptimeMillis()
            postInvalidateOnAnimation()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (tickerText.isEmpty()) return

        val now = SystemClock.uptimeMillis()
        if (lastFrameMs == 0L) lastFrameMs = now
        val dtSec = ((now - lastFrameMs).coerceIn(0L, 100L)) / 1000f
        lastFrameMs = now

        if (isScrolling) {
            scrollOffset += speedPxPerSec * dtSec
        }

        val unit = textWidth.coerceAtLeast(1f)
        if (scrollOffset >= unit) {
            scrollOffset %= unit
        }

        val fm = paint.fontMetrics

        if (!verticalMode) {
            val baseline = (height / 2f) - (fm.ascent + fm.descent) / 2f
            var x = -scrollOffset
            while (x < width) {
                canvas.drawText(tickerText, x, baseline, paint)
                x += unit
            }
        } else {
            canvas.save()
            canvas.translate(width / 2f, height.toFloat())
            canvas.rotate(-90f)
            val baseline = -(fm.ascent + fm.descent) / 2f
            var x = -scrollOffset
            while (x < height) {
                canvas.drawText(tickerText, x, baseline, paint)
                x += unit
            }
            canvas.restore()
        }

        if (isScrolling) {
            postInvalidateOnAnimation()
        }
    }
}
