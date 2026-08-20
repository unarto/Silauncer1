package com.silauncer.cepat.touch

import android.content.Context
import android.view.MotionEvent
import android.view.View
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Intercepts and dispatches MotionEvents to active touch controllers in DragLayer / Workspace.
 */
class TouchDispatcher @JvmOverloads constructor(
    private val context: Context,
    private val workspaceTouchListener: WorkspaceTouchListener? = null
) {

    private val touchControllers: MutableList<AbstractStateChangeTouchController> = CopyOnWriteArrayList()
    private var activeController: AbstractStateChangeTouchController? = null

    fun addTouchController(controller: AbstractStateChangeTouchController) {
        if (!touchControllers.contains(controller)) {
            touchControllers.add(controller)
        }
    }

    fun removeTouchController(controller: AbstractStateChangeTouchController) {
        touchControllers.remove(controller)
        if (activeController == controller) {
            activeController = null
        }
    }

    fun clearControllers() {
        touchControllers.clear()
        activeController = null
    }

    /**
     * Called during onInterceptTouchEvent. Checks if any controller wants to intercept the gesture.
     */
    fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (ev.action == MotionEvent.ACTION_DOWN) {
            activeController = null
        }

        for (controller in touchControllers) {
            if (controller.onControllerInterceptTouchEvent(ev)) {
                activeController = controller
                return true
            }
        }
        return false
    }

    /**
     * Called during onTouchEvent. Routes touch event to the active controller or workspace listener.
     */
    fun onTouchEvent(v: View, ev: MotionEvent): Boolean {
        val controller = activeController
        if (controller != null) {
            val handled = controller.onControllerTouchEvent(ev)
            if (ev.action == MotionEvent.ACTION_UP || ev.action == MotionEvent.ACTION_CANCEL) {
                activeController = null
            }
            return handled
        }

        if (workspaceTouchListener != null) {
            return workspaceTouchListener.onTouch(v, ev)
        }

        return false
    }
}
