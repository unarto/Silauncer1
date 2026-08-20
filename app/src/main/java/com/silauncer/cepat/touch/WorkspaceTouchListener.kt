package com.silauncer.cepat.touch

import android.graphics.PointF
import android.graphics.Rect
import android.view.GestureDetector
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration

enum class LauncherState {
    NORMAL,
    ALL_APPS,
    EDIT_MODE
}

/**
 * Helper class to handle touch on empty space in workspace and show options popup on long press
 * following AOSP Launcher3 WorkspaceTouchListener architecture.
 */
open class WorkspaceTouchListener @JvmOverloads constructor(
    private val workspaceView: View,
    private val isFolderOpenProvider: (() -> Boolean)? = null,
    private val isNormalStateProvider: (() -> Boolean)? = null,
    private val edgeMarginPxProvider: (() -> Int)? = null,
    private val insetsProvider: (() -> Rect)? = null,
    private val onShowOptions: ((x: Float, y: Float) -> Unit)? = null
) : GestureDetector.SimpleOnGestureListener(), View.OnTouchListener {

    enum class State {
        CANCELLED,
        REQUESTED,
        PENDING_PARENT_INFORM,
        COMPLETED
    }

    companion object {
        const val STATE_CANCELLED = 0
        const val STATE_REQUESTED = 1
        const val STATE_PENDING_PARENT_INFORM = 2
        const val STATE_COMPLETED = 3
    }

    var longPressState: Int = STATE_CANCELLED
        protected set

    val touchDownPoint = PointF()
    private val tempRect = Rect()
    private val touchSlop: Float = 2 * ViewConfiguration.get(workspaceView.context).scaledTouchSlop.toFloat()

    private val gestureDetector = GestureDetector(workspaceView.context, this)

    override fun onTouch(view: View, ev: MotionEvent): Boolean {
        gestureDetector.onTouchEvent(ev)

        val action = ev.actionMasked
        if (action == MotionEvent.ACTION_DOWN) {
            // Check if we can handle long press.
            var handleLongPress = canHandleLongPress()

            if (handleLongPress) {
                // Edge Inset Guard: Check if event is not near screen edges
                val edgeMarginPx = edgeMarginPxProvider?.invoke()
                    ?: (16 * workspaceView.resources.displayMetrics.density).toInt()
                val insets = insetsProvider?.invoke() ?: Rect(0, 0, 0, 0)
                val width = if (workspaceView.width > 0) workspaceView.width else workspaceView.resources.displayMetrics.widthPixels
                val height = if (workspaceView.height > 0) workspaceView.height else workspaceView.resources.displayMetrics.heightPixels

                tempRect.set(
                    insets.left,
                    insets.top,
                    width - insets.right,
                    height - insets.bottom
                )
                tempRect.inset(edgeMarginPx, edgeMarginPx)
                handleLongPress = tempRect.contains(ev.x.toInt(), ev.y.toInt())
            }

            if (handleLongPress) {
                longPressState = STATE_REQUESTED
                touchDownPoint.set(ev.x, ev.y)

                // Mouse right button ACTION_DOWN should immediately show menu
                if (ev.isMouseRightClick()) {
                    maybeShowMenu()
                    return true
                }
            }

            workspaceView.onTouchEvent(ev)
            return true
        }

        if (longPressState == STATE_PENDING_PARENT_INFORM) {
            // Inform workspace to cancel touch handling by sending synthesized ACTION_CANCEL
            val cancelEvent = MotionEvent.obtain(ev).apply {
                this.action = MotionEvent.ACTION_CANCEL
            }
            workspaceView.onTouchEvent(cancelEvent)
            cancelEvent.recycle()

            longPressState = STATE_COMPLETED
        }

        val result: Boolean
        if (longPressState == STATE_COMPLETED) {
            // We have handled the touch, so workspace does not need to know anything anymore.
            result = true
        } else if (longPressState == STATE_REQUESTED) {
            workspaceView.onTouchEvent(ev)
            if (action == MotionEvent.ACTION_MOVE &&
                PointF.length(touchDownPoint.x - ev.x, touchDownPoint.y - ev.y) > touchSlop
            ) {
                cancelLongPress()
            }
            result = true
        } else {
            result = false
        }

        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            cancelLongPress()
        }

        return result
    }

    open fun canHandleLongPress(): Boolean {
        val folderOpen = isFolderOpenProvider?.invoke() ?: false
        val isNormalState = isNormalStateProvider?.invoke() ?: true
        return !folderOpen && isNormalState
    }

    fun cancelLongPress() {
        longPressState = STATE_CANCELLED
    }

    override fun onLongPress(e: MotionEvent) {
        maybeShowMenu()
    }

    fun maybeShowMenu() {
        if (longPressState == STATE_REQUESTED) {
            if (canHandleLongPress()) {
                longPressState = STATE_PENDING_PARENT_INFORM
                workspaceView.parent?.requestDisallowInterceptTouchEvent(true)

                workspaceView.performHapticFeedback(
                    HapticFeedbackConstants.LONG_PRESS,
                    HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
                )

                onShowOptions?.invoke(touchDownPoint.x, touchDownPoint.y)
            } else {
                cancelLongPress()
            }
        }
    }

    private fun MotionEvent.isMouseRightClick(): Boolean {
        return (this.buttonState and MotionEvent.BUTTON_SECONDARY) != 0
    }
}
