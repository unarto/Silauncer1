package com.silauncer.cepat.touch

import android.content.Context
import android.view.MotionEvent
import com.silauncer.cepat.launcher.LauncherActivity

/**
 * Controller for handling swipe gestures back to the Home screen from Overview / Edit Mode.
 */
class NavToHomeScreenTouchController @JvmOverloads constructor(
    context: Context,
    launcherActivity: LauncherActivity? = null
) : AbstractStateChangeTouchController(context, launcherActivity, SingleAxisSwipeDetector.VERTICAL) {

    var onNavToHomeListener: ((progress: Float, completed: Boolean) -> Unit)? = null

    override fun canInterceptTouch(ev: MotionEvent): Boolean {
        // Intercept when in Edit mode or Overview state
        return currentState == LauncherState.EDIT_MODE
    }

    override fun getShiftDirections(): Int {
        return SingleAxisSwipeDetector.DIRECTION_BOTH
    }

    override fun getTargetState(currentState: LauncherState, isMovingForward: Boolean): LauncherState {
        return LauncherState.NORMAL
    }

    override fun initCurrentAnimation(targetState: LauncherState): Float {
        return 1f
    }

    override fun onProgressUpdated(progress: Float) {
        onNavToHomeListener?.invoke(progress, false)
    }

    override fun onAnimationToStateCompleted(finalState: LauncherState) {
        super.onAnimationToStateCompleted(finalState)
        onNavToHomeListener?.invoke(1f, finalState == LauncherState.NORMAL)
    }
}
