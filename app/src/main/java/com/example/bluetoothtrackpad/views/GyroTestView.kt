package com.example.bluetoothtrackpad.views

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.bluetoothtrackpad.R
import kotlin.math.min

class GyroTestView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var pointerX = 0f // Normalized offset from center in px
    private var pointerY = 0f
    private var totalDx = 0
    private var totalDy = 0

    private val trail = ArrayDeque<PointF>()
    private val maxTrailSize = 48

    var isPointerActive: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    // Semantic theme colors (Light & Dark, Red/Green/Yellow/White/Gray - Zero Blue)
    private val bgPaint = Paint().apply { color = ContextCompat.getColor(context, R.color.bg_canvas) }
    private val sheetShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.bg_shadow); style = Paint.Style.FILL }
    private val sheetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.bg_surface); style = Paint.Style.FILL }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.grid_line); strokeWidth = 2f }
    private val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.axis_line); strokeWidth = 3f }
    private val centerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.accent_amber); style = Paint.Style.STROKE; strokeWidth = 3f }

    private val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.accent_green)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 6f
    }

    private val pointerShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#40000000"); style = Paint.Style.FILL }
    private val pointerHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.bg_surface); style = Paint.Style.FILL }
    private val pointerPaintActive = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.accent_green); style = Paint.Style.FILL }
    private val pointerPaintPaused = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.accent_red); style = Paint.Style.FILL }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_muted)
        textSize = 26f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.MONOSPACE
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        clampPointer()
    }

    fun movePointer(dx: Float, dy: Float) {
        pointerX += dx
        pointerY += dy
        totalDx += dx.toInt()
        totalDy += dy.toInt()
        clampPointer()

        trail.addLast(PointF(pointerX, pointerY))
        while (trail.size > maxTrailSize) {
            trail.removeFirst()
        }
        invalidate()
    }

    fun recenter() {
        pointerX = 0f
        pointerY = 0f
        totalDx = 0
        totalDy = 0
        trail.clear()
        invalidate()
    }

    fun getPosition(): Pair<Int, Int> = Pair(pointerX.toInt(), pointerY.toInt())

    private fun clampPointer() {
        if (width <= 0 || height <= 0) return
        val maxX = (width / 2f) - 44f
        val maxY = (height / 2f) - 44f
        if (maxX > 0 && maxY > 0) {
            pointerX = pointerX.coerceIn(-maxX, maxX)
            pointerY = pointerY.coerceIn(-maxY, maxY)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val pad = 16f
        val sheetRect = RectF(pad, pad, width - pad, height - pad)
        val shadowRect = RectF(sheetRect.left, sheetRect.top + 6f, sheetRect.right, sheetRect.bottom + 6f)
        canvas.drawRoundRect(shadowRect, 28f, 28f, sheetShadowPaint)
        canvas.drawRoundRect(sheetRect, 28f, 28f, sheetPaint)

        canvas.save()
        val clipPath = Path().apply { addRoundRect(sheetRect, 28f, 28f, Path.Direction.CW) }
        canvas.clipPath(clipPath)

        val cx = sheetRect.centerX()
        val cy = sheetRect.centerY()

        // Draw coordinate sheet grid
        val step = 64f
        var gx = cx % step
        while (gx < sheetRect.right) {
            canvas.drawLine(gx, sheetRect.top, gx, sheetRect.bottom, gridPaint)
            gx += step
        }
        var gy = cy % step
        while (gy < sheetRect.bottom) {
            canvas.drawLine(sheetRect.left, gy, sheetRect.right, gy, gridPaint)
            gy += step
        }

        // Crosshair axes & origin ring
        canvas.drawLine(sheetRect.left, cy, sheetRect.right, cy, axisPaint)
        canvas.drawLine(cx, sheetRect.top, cx, sheetRect.bottom, axisPaint)
        val ringR = min(sheetRect.width(), sheetRect.height()) * 0.08f
        canvas.drawCircle(cx, cy, ringR, centerRingPaint)
        canvas.drawText("(0,0)", cx + ringR + 46f, cy - 12f, labelPaint)

        // Draw motion trail
        if (trail.size >= 2) {
            val pts = trail.toList()
            for (i in 1 until pts.size) {
                val alpha = ((i.toFloat() / pts.size) * 200).toInt().coerceIn(30, 220)
                trailPaint.alpha = alpha
                canvas.drawLine(
                    cx + pts[i - 1].x, cy + pts[i - 1].y,
                    cx + pts[i].x, cy + pts[i].y,
                    trailPaint
                )
            }
        }

        // Draw pointer dot
        val px = cx + pointerX
        val py = cy + pointerY
        canvas.drawCircle(px, py + 4f, 20f, pointerShadowPaint)
        canvas.drawCircle(px, py, 20f, pointerHaloPaint)
        canvas.drawCircle(px, py, 14f, if (isPointerActive) pointerPaintActive else pointerPaintPaused)

        canvas.restore()
    }
}
