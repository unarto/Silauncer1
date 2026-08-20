package com.silauncer.cepat.launcher

import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration

class CheckLongPressHelper(private val view: View, private val listener: View.OnLongClickListener? = null) {
    private val slop: Float = ViewConfiguration.get(view.context).scaledTouchSlop.toFloat()
    private var longPressTimeoutFactor = 0.75f
    private var hasPerformedLongPress = false
    private var pendingCheckForLongPress: Runnable? = null

    fun onTouchEvent(ev: MotionEvent) {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                cancelLongPress()
                postCheckForLongPress()
            }
            MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_UP -> cancelLongPress()
            MotionEvent.ACTION_MOVE -> {
                if (!pointInView(view, ev.x, ev.y, slop)) {
                    cancelLongPress()
                }
            }
        }
    }

    private fun postCheckForLongPress() {
        hasPerformedLongPress = false
        if (pendingCheckForLongPress == null) {
            pendingCheckForLongPress = Runnable { triggerLongPress() }
        }
        view.postDelayed(pendingCheckForLongPress, (ViewConfiguration.getLongPressTimeout() * longPressTimeoutFactor).toLong())
    }

    fun cancelLongPress() {
        hasPerformedLongPress = false
        clearCallbacks()
    }

    fun hasPerformedLongPress(): Boolean {
        return hasPerformedLongPress
    }

    private fun triggerLongPress() {
        if (view.parent != null && view.hasWindowFocus() && !hasPerformedLongPress) {
            val handled = listener?.onLongClick(view) ?: view.performLongClick()
            if (handled) {
                view.isPressed = false
                hasPerformedLongPress = true
            }
            clearCallbacks()
        }
    }

    private fun clearCallbacks() {
        pendingCheckForLongPress?.let {
            view.removeCallbacks(it)
            pendingCheckForLongPress = null
        }
    }

    private fun pointInView(v: View, localX: Float, localY: Float, slop: Float): Boolean {
        // localX and localY are from RecyclerView's MotionEvent, meaning they are relative to the RecyclerView, not the view (v).
        // We must check if the touch falls within the child view's bounds inside the RecyclerView.
        return localX >= v.left - slop && localY >= v.top - slop && localX < v.right + slop && localY < v.bottom + slop
    }
}
