package com.silauncer.cepat.touch

import android.content.Context
import android.view.MotionEvent
import com.silauncer.cepat.launcher.LauncherActivity

/**
 * Controller for vertical swipe gestures transitioning between NORMAL state and ALL_APPS state.
 */
class AllAppsSwipeController @JvmOverloads constructor(
    context: Context,
    launcherActivity: LauncherActivity? = null
) : AbstractStateChangeTouchController(context, launcherActivity, SingleAxisSwipeDetector.VERTICAL) {

    var onAllAppsStateChangeListener: ((state: LauncherState, progress: Float) -> Unit)? = null

    override fun canInterceptTouch(ev: MotionEvent): Boolean {
        // Allow swipe up from normal state or swipe down from AllApps state
        return currentState == LauncherState.NORMAL || currentState == LauncherState.ALL_APPS
    }

    override fun getShiftDirections(): Int {
        return if (currentState == LauncherState.NORMAL) {
            SingleAxisSwipeDetector.DIRECTION_POSITIVE // Swipe UP to open All Apps
        } else {
            SingleAxisSwipeDetector.DIRECTION_NEGATIVE // Swipe DOWN to close All Apps
        }
    }

    override fun getTargetState(currentState: LauncherState, isMovingForward: Boolean): LauncherState {
        return if (currentState == LauncherState.NORMAL) {
            if (isMovingForward) LauncherState.ALL_APPS else LauncherState.NORMAL
        } else {
            if (isMovingForward) LauncherState.NORMAL else LauncherState.ALL_APPS
        }
    }

    override fun initCurrentAnimation(targetState: LauncherState): Float {
        return if (targetState == LauncherState.ALL_APPS) -1f else 1f
    }

    override fun onProgressUpdated(progress: Float) {
        onAllAppsStateChangeListener?.invoke(targetState, progress)
    }

    override fun onAnimationToStateCompleted(finalState: LauncherState) {
        super.onAnimationToStateCompleted(finalState)
        onAllAppsStateChangeListener?.invoke(finalState, if (finalState == LauncherState.ALL_APPS) 1f else 0f)
    }
}
