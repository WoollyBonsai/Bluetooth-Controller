package com.example.bluetoothtrackpad.views

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.bluetoothtrackpad.R
import com.example.bluetoothtrackpad.models.CustomLayout
import com.example.bluetoothtrackpad.models.LayoutWidget
import com.example.bluetoothtrackpad.models.WidgetType

@SuppressLint("ViewConstructor")
class CustomLayoutRenderer(context: Context, private val layoutConfig: CustomLayout, private val listener: Listener) : FrameLayout(context) {

    interface Listener {
        fun onMacroTriggered(keycodes: List<Byte>)
        // Dpad/Joystick omitted for initial simplicity
    }

    init {
        setBackgroundColor(ContextCompat.getColor(context, R.color.bg_canvas))
        layoutConfig.widgets.forEach { widget ->
            val view = TextView(context).apply {
                text = widget.label
                setTextColor(ContextCompat.getColor(context, R.color.text_on_accent))
                gravity = android.view.Gravity.CENTER
                setBackgroundColor(
                    ContextCompat.getColor(
                        context,
                        if (widget.type == WidgetType.BUTTON) R.color.accent_green else R.color.accent_amber
                    )
                )
                x = widget.x
                y = widget.y
                layoutParams = LayoutParams(widget.width.toInt(), widget.height.toInt())
            }

            view.setOnTouchListener { v, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        v.alpha = 0.5f
                        if (widget.type == WidgetType.BUTTON && widget.boundKeycodes.isNotEmpty()) {
                            listener.onMacroTriggered(widget.boundKeycodes)
                        }
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.alpha = 1.0f
                    }
                }
                true
            }
            addView(view)
        }
    }
}
