package com.example.bluetoothtrackpad.views

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import com.example.bluetoothtrackpad.R
import kotlin.math.*

class GamepadView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    interface Listener {
        fun onGamepadReport(buttons: Short, dpad: Byte, lx: Byte, ly: Byte, lt: Byte, rx: Byte, ry: Byte, rt: Byte)
    }

    var listener: Listener? = null

    // Layout config
    private var isPortrait = false

    // Button states
    private var buttonsMask: Short = 0
    private var currentDpad: Byte = 0
    
    // Joystick states (0-255, center 128)
    private var leftStickX: Byte = 128.toByte()
    private var leftStickY: Byte = 128.toByte()
    private var rightStickX: Byte = 128.toByte()
    private var rightStickY: Byte = 128.toByte()
    private var leftTrigger: Byte = 0.toByte()
    private var rightTrigger: Byte = 0.toByte()

    // Touch pointers mapping
    private val activePointers = mutableMapOf<Int, String>()

    // Theme-aware paints (Red/Green/Amber/White/Neutral Gray - Zero Blue)
    private val primaryTextColor = ContextCompat.getColor(context, R.color.text_primary)
    private val bgPaint = Paint().apply { color = ContextCompat.getColor(context, R.color.bg_canvas) }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.bg_shadow); style = Paint.Style.FILL }
    private val btnUpPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.bg_surface); style = Paint.Style.FILL }
    private val btnDownPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.bg_surface_pressed); style = Paint.Style.FILL }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primaryTextColor; textAlign = Paint.Align.CENTER; textSize = 38f; typeface = Typeface.DEFAULT_BOLD }

    private val stickBasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.bg_stick_base); style = Paint.Style.FILL }
    private val stickThumbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.bg_surface); style = Paint.Style.FILL }
    private val dpadCapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.bg_surface); style = Paint.Style.FILL }

    private val colorA = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.accent_green) } // Green
    private val colorB = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.accent_red) } // Red
    private val colorX = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.text_secondary) } // High-contrast gray
    private val colorY = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.accent_amber) } // Amber

    // Rects & Centers
    private var leftStickCenter = PointF()
    private var leftStickCurrent = PointF()
    private var leftStickAnchor = PointF()
    private var stickRadius = 0f
    private var thumbRadius = 0f

    private var rightStickCenter = PointF()
    private var rightStickCurrent = PointF()
    private var rightStickAnchor = PointF()

    private var dpadCenter = PointF()
    private var dpadRadius = 0f

    private val btns = mutableMapOf<String, RectF>()

    // IDs for buttons (1 to 16, 0-indexed bit shifts):
    // Bit 0: A, Bit 1: B, Bit 2: X, Bit 3: Y
    // Bit 4: LB, Bit 5: RB
    // Bit 6: Select / View, Bit 7: Start / Menu
    // Bit 8: W / Guide (Xbox), Bit 9: L3 (Left Stick), Bit 10: R3 (Right Stick)
    private val btnMasks = mapOf(
        "A" to (1 shl 0),
        "B" to (1 shl 1),
        "X" to (1 shl 2),
        "Y" to (1 shl 3),
        "LB" to (1 shl 4),
        "RB" to (1 shl 5),
        "Select" to (1 shl 6),
        "Start" to (1 shl 7),
        "W" to (1 shl 8),
        "L3" to (1 shl 9),
        "R3" to (1 shl 10)
    )

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        isPortrait = h > w
        buildLayout(w.toFloat(), h.toFloat())
    }

    private fun buildLayout(w: Float, h: Float) {
        btns.clear()
        val unit = min(w, h) / 10f
        
        if (!isPortrait) {
            // LANDSCAPE LAYOUT
            stickRadius = unit * 1.5f
            thumbRadius = stickRadius * 0.6f
            
            // Left Stick
            leftStickCenter.set(w * 0.2f, h * 0.4f)
            leftStickCurrent.set(leftStickCenter)
            
            // D-Pad (Below Left Stick)
            dpadCenter.set(w * 0.35f, h * 0.7f)
            dpadRadius = unit * 1.2f
            
            // Right Stick (Below ABXY)
            rightStickCenter.set(w * 0.65f, h * 0.7f)
            rightStickCurrent.set(rightStickCenter)
            
            // ABXY
            val abxyCenter = PointF(w * 0.8f, h * 0.4f)
            val btnR = unit * 0.6f
            val spacing = unit * 1.4f
            btns["Y"] = RectF(abxyCenter.x - btnR, abxyCenter.y - spacing - btnR, abxyCenter.x + btnR, abxyCenter.y - spacing + btnR)
            btns["A"] = RectF(abxyCenter.x - btnR, abxyCenter.y + spacing - btnR, abxyCenter.x + btnR, abxyCenter.y + spacing + btnR)
            btns["X"] = RectF(abxyCenter.x - spacing - btnR, abxyCenter.y - btnR, abxyCenter.x - spacing + btnR, abxyCenter.y + btnR)
            btns["B"] = RectF(abxyCenter.x + spacing - btnR, abxyCenter.y - btnR, abxyCenter.x + spacing + btnR, abxyCenter.y + btnR)

            // Bumpers & Triggers
            val trW = unit * 2f
            val trH = unit * 0.8f
            btns["LT"] = RectF(w * 0.1f, h * 0.05f, w * 0.1f + trW, h * 0.05f + trH)
            btns["LB"] = RectF(w * 0.1f, h * 0.15f, w * 0.1f + trW, h * 0.15f + trH)
            
            btns["RT"] = RectF(w * 0.9f - trW, h * 0.05f, w * 0.9f, h * 0.05f + trH)
            btns["RB"] = RectF(w * 0.9f - trW, h * 0.15f, w * 0.9f, h * 0.15f + trH)

            // Center Buttons
            val cw = w * 0.5f
            btns["W"] = RectF(cw - btnR, h * 0.15f - btnR, cw + btnR, h * 0.15f + btnR)
            btns["Select"] = RectF(cw - unit * 2.55f, h * 0.4f - btnR * 0.72f, cw - unit * 0.7f, h * 0.4f + btnR * 0.72f)
            btns["Start"] = RectF(cw + unit * 0.7f, h * 0.4f - btnR * 0.72f, cw + unit * 2.55f, h * 0.4f + btnR * 0.72f)
        } else {
            // PORTRAIT LAYOUT
            stickRadius = unit * 1.5f
            thumbRadius = stickRadius * 0.6f
            
            // Left Stick
            leftStickCenter.set(w * 0.25f, h * 0.6f)
            leftStickCurrent.set(leftStickCenter)
            
            // D-Pad
            dpadCenter.set(w * 0.25f, h * 0.85f)
            dpadRadius = unit * 1.2f
            
            // Right Stick
            rightStickCenter.set(w * 0.75f, h * 0.85f)
            rightStickCurrent.set(rightStickCenter)
            
            // ABXY
            val abxyCenter = PointF(w * 0.75f, h * 0.6f)
            val btnR = unit * 0.6f
            val spacing = unit * 1.4f
            btns["Y"] = RectF(abxyCenter.x - btnR, abxyCenter.y - spacing - btnR, abxyCenter.x + btnR, abxyCenter.y - spacing + btnR)
            btns["A"] = RectF(abxyCenter.x - btnR, abxyCenter.y + spacing - btnR, abxyCenter.x + btnR, abxyCenter.y + spacing + btnR)
            btns["X"] = RectF(abxyCenter.x - spacing - btnR, abxyCenter.y - btnR, abxyCenter.x - spacing + btnR, abxyCenter.y + btnR)
            btns["B"] = RectF(abxyCenter.x + spacing - btnR, abxyCenter.y - btnR, abxyCenter.x + spacing + btnR, abxyCenter.y + btnR)

            // Bumpers & Triggers
            val trW = w * 0.4f
            val trH = unit * 1.5f
            btns["LT"] = RectF(w * 0.05f, h * 0.05f, w * 0.05f + trW, h * 0.05f + trH)
            btns["LB"] = RectF(w * 0.05f, h * 0.05f + trH + 20f, w * 0.05f + trW, h * 0.05f + trH * 2 + 20f)
            
            btns["RT"] = RectF(w * 0.95f - trW, h * 0.05f, w * 0.95f, h * 0.05f + trH)
            btns["RB"] = RectF(w * 0.95f - trW, h * 0.05f + trH + 20f, w * 0.95f, h * 0.05f + trH * 2 + 20f)

            // Center Buttons
            val cw = w * 0.5f
            btns["W"] = RectF(cw - btnR, h * 0.35f - btnR, cw + btnR, h * 0.35f + btnR)
            btns["Select"] = RectF(cw - unit * 2.5f, h * 0.45f - btnR*0.5f, cw - unit * 0.5f, h * 0.45f + btnR*0.5f)
            btns["Start"] = RectF(cw + unit * 0.5f, h * 0.45f - btnR*0.5f, cw + unit * 2.5f, h * 0.45f + btnR*0.5f)
        }
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
        
        // Draw Buttons with soft depth shadows
        for ((name, rect) in btns) {
            val isPressed = activePointers.containsValue(name)
            val paint = if (isPressed) btnDownPaint else btnUpPaint
            
            if (name in listOf("A", "B", "X", "Y", "W")) {
                if (!isPressed) {
                    canvas.drawCircle(rect.centerX(), rect.centerY() + 5f, rect.width() / 2, shadowPaint)
                }
                canvas.drawCircle(rect.centerX(), rect.centerY(), rect.width() / 2, paint)
                
                val txtColor = when(name) {
                    "A" -> colorA; "B" -> colorB; "X" -> colorX; "Y" -> colorY; else -> textPaint
                }
                val prevColor = textPaint.color
                textPaint.color = txtColor.color
                canvas.drawText(name, rect.centerX(), rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2, textPaint)
                textPaint.color = prevColor
            } else {
                if (!isPressed) {
                    canvas.drawRoundRect(RectF(rect.left, rect.top + 5f, rect.right, rect.bottom + 5f), 20f, 20f, shadowPaint)
                }
                canvas.drawRoundRect(rect, 20f, 20f, paint)
                textPaint.color = primaryTextColor
                canvas.drawText(name, rect.centerX(), rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2, textPaint)
            }
        }

        // Draw D-Pad with depth shadow
        canvas.drawCircle(dpadCenter.x, dpadCenter.y, dpadRadius, stickBasePaint)
        val dpadPressed = activePointers.containsValue("DPAD")
        if (dpadPressed) {
            canvas.drawCircle(dpadCenter.x, dpadCenter.y, dpadRadius * 0.8f, btnDownPaint)
        }
        val dVert = RectF(dpadCenter.x - dpadRadius * 0.3f, dpadCenter.y - dpadRadius * 0.9f, dpadCenter.x + dpadRadius * 0.3f, dpadCenter.y + dpadRadius * 0.9f)
        val dHorz = RectF(dpadCenter.x - dpadRadius * 0.9f, dpadCenter.y - dpadRadius * 0.3f, dpadCenter.x + dpadRadius * 0.9f, dpadCenter.y + dpadRadius * 0.3f)
        canvas.drawRoundRect(RectF(dVert.left, dVert.top + 4f, dVert.right, dVert.bottom + 4f), 14f, 14f, shadowPaint)
        canvas.drawRoundRect(RectF(dHorz.left, dHorz.top + 4f, dHorz.right, dHorz.bottom + 4f), 14f, 14f, shadowPaint)
        canvas.drawRoundRect(dVert, 14f, 14f, dpadCapPaint)
        canvas.drawRoundRect(dHorz, 14f, 14f, dpadCapPaint)

        // Draw Left Stick
        canvas.drawCircle(leftStickCenter.x, leftStickCenter.y, stickRadius, stickBasePaint)
        canvas.drawCircle(leftStickCurrent.x, leftStickCurrent.y + 5f, thumbRadius, shadowPaint)
        canvas.drawCircle(leftStickCurrent.x, leftStickCurrent.y, thumbRadius, stickThumbPaint)
        
        // Draw Right Stick
        canvas.drawCircle(rightStickCenter.x, rightStickCenter.y, stickRadius, stickBasePaint)
        canvas.drawCircle(rightStickCurrent.x, rightStickCurrent.y + 5f, thumbRadius, shadowPaint)
        canvas.drawCircle(rightStickCurrent.x, rightStickCurrent.y, thumbRadius, stickThumbPaint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked
        val pointerIndex = event.actionIndex
        val pointerId = event.getPointerId(pointerIndex)
        val x = event.getX(pointerIndex)
        val y = event.getY(pointerIndex)
        
        var stateChanged = false

        when (action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                var handled = false
                // Check Buttons
                for ((name, rect) in btns) {
                    val hit = RectF(rect.left - 30, rect.top - 30, rect.right + 30, rect.bottom + 30) // even larger hitbox
                    if (hit.contains(x, y)) {
                        activePointers[pointerId] = name
                        if (name == "LT") {
                            leftTrigger = 255.toByte()
                        } else if (name == "RT") {
                            rightTrigger = 255.toByte()
                        } else {
                            buttonsMask = (buttonsMask.toInt() or btnMasks[name]!!).toShort()
                        }
                        stateChanged = true
                        handled = true
                        break
                    }
                }
                // Check D-Pad
                if (!handled && dist(x, y, dpadCenter.x, dpadCenter.y) < dpadRadius) {
                    activePointers[pointerId] = "DPAD"
                    updateDpad(x, y)
                    stateChanged = true
                    handled = true
                }
                // Check floating joysticks (split screen)
                if (!handled) {
                    if (x < width / 2) {
                        activePointers[pointerId] = "L_STICK"
                        leftStickAnchor.set(x, y)
                        updateStick(x, y, true)
                        stateChanged = true
                    } else {
                        activePointers[pointerId] = "R_STICK"
                        rightStickAnchor.set(x, y)
                        updateStick(x, y, false)
                        stateChanged = true
                    }
                }
            }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) {
                    val pId = event.getPointerId(i)
                    val px = event.getX(i)
                    val py = event.getY(i)
                    
                    val target = activePointers[pId]
                    if (target == "L_STICK") {
                        updateStick(px, py, true)
                        stateChanged = true
                    } else if (target == "R_STICK") {
                        updateStick(px, py, false)
                        stateChanged = true
                    } else if (target == "DPAD") {
                        updateDpad(px, py)
                        stateChanged = true
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                val target = activePointers.remove(pointerId)
                if (target == "L_STICK") {
                    leftStickAnchor.set(leftStickCenter)
                    leftStickCurrent.set(leftStickCenter)
                    leftStickX = 128.toByte(); leftStickY = 128.toByte()
                    stateChanged = true
                } else if (target == "R_STICK") {
                    rightStickAnchor.set(rightStickCenter)
                    rightStickCurrent.set(rightStickCenter)
                    rightStickX = 128.toByte(); rightStickY = 128.toByte()
                    stateChanged = true
                } else if (target == "DPAD") {
                    currentDpad = 0
                    stateChanged = true
                } else if (target == "LT") {
                    leftTrigger = 0.toByte()
                    stateChanged = true
                } else if (target == "RT") {
                    rightTrigger = 0.toByte()
                    stateChanged = true
                } else if (target != null && btnMasks.containsKey(target)) {
                    buttonsMask = (buttonsMask.toInt() and btnMasks[target]!!.inv()).toShort()
                    stateChanged = true
                }
            }
        }

        if (stateChanged) {
            invalidate()
            sendReport()
        }
        return true
    }

    private fun updateStick(px: Float, py: Float, isLeft: Boolean) {
        val anchor = if (isLeft) leftStickAnchor else rightStickAnchor
        val current = if (isLeft) leftStickCurrent else rightStickCurrent
        
        val dx = px - anchor.x
        val dy = py - anchor.y
        val dist = sqrt(dx * dx + dy * dy)
        val deadzone = stickRadius * 0.1f // 10% deadzone for hall-effect feel
        
        if (dist < deadzone) {
            current.x = anchor.x
            current.y = anchor.y
        } else if (dist > stickRadius) {
            val angle = atan2(dy, dx)
            current.x = anchor.x + cos(angle) * stickRadius
            current.y = anchor.y + sin(angle) * stickRadius
        } else {
            current.x = px
            current.y = py
        }

        // Smooth curve mapping to 0-255 outside deadzone
        val mappedX = if (dist < deadzone) 128 else ((current.x - anchor.x) / stickRadius * 127 + 128).toInt().coerceIn(0, 255)
        val mappedY = if (dist < deadzone) 128 else ((current.y - anchor.y) / stickRadius * 127 + 128).toInt().coerceIn(0, 255)
        
        if (isLeft) {
            leftStickX = mappedX.toByte()
            leftStickY = mappedY.toByte()
        } else {
            rightStickX = mappedX.toByte()
            rightStickY = mappedY.toByte()
        }
    }
    
    private fun updateDpad(px: Float, py: Float) {
        val dx = px - dpadCenter.x
        val dy = py - dpadCenter.y
        
        currentDpad = 0
        if (abs(dx) > abs(dy)) {
            currentDpad = if (dx > 0) 3 else 7 // 3=Right, 7=Left (HAT uses 1=Up, 2=UR, 3=R, 4=DR, 5=D, 6=DL, 7=L, 8=UL, 0=Neutral)
        } else {
            currentDpad = if (dy > 0) 5 else 1 // 5=Down, 1=Up
        }
    }

    private fun sendReport() {
        listener?.onGamepadReport(buttonsMask, currentDpad, leftStickX, leftStickY, leftTrigger, rightStickX, rightStickY, rightTrigger)
    }

    private fun dist(x1: Float, y1: Float, x2: Float, y2: Float) = sqrt((x1 - x2).pow(2) + (y1 - y2).pow(2))
}
