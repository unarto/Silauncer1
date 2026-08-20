package com.silauncer.cepat.touch

import android.content.Context
import android.view.MotionEvent
import android.view.ViewConfiguration
import com.silauncer.cepat.launcher.LauncherActivity

/**
 * Abstract controller for handling swipe gestures that transition between LauncherStates.
 */
abstract class AbstractStateChangeTouchController @JvmOverloads constructor(
    protected val context: Context,
    protected var launcherActivity: LauncherActivity? = null,
    detectorDirection: SingleAxisSwipeDetector.Direction = SingleAxisSwipeDetector.VERTICAL
) : SingleAxisSwipeDetector.Listener {

    protected val detector: SingleAxisSwipeDetector = SingleAxisSwipeDetector(
        context,
        ViewConfiguration.get(context),
        this,
        detectorDirection,
        false
    )

    protected var startContainerType: Int = 0
    protected var currentState: LauncherState = LauncherState.NORMAL
    protected var targetState: LauncherState = LauncherState.NORMAL
    protected var currentProgress: Float = 0f
    protected var progressMultiplier: Float = 0f
    protected var isGoingToTarget: Boolean = false

    open fun onControllerTouchEvent(ev: MotionEvent): Boolean {
        return detector.onTouchEvent(ev)
    }

    open fun onControllerInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (ev.action == MotionEvent.ACTION_DOWN) {
            val canIntercept = canInterceptTouch(ev)
            if (canIntercept) {
                detector.setDetectableScrollConditions(getShiftDirections(), false)
            }
        }
        detector.onTouchEvent(ev)
        return detector.isDraggingOrSettling()
    }

    protected abstract fun canInterceptTouch(ev: MotionEvent): Boolean
    protected abstract fun getShiftDirections(): Int
    protected abstract fun getTargetState(currentState: LauncherState, isMovingForward: Boolean): LauncherState
    protected abstract fun initCurrentAnimation(targetState: LauncherState): Float

    override fun onDragStart(start: Boolean, startDisplacement: Float) {
        if (start) {
            val isMovingForward = detector.wasInitialTouchPositive()
            targetState = getTargetState(currentState, isMovingForward)
            progressMultiplier = initCurrentAnimation(targetState)
        }
    }

    override fun onDrag(displacement: Float): Boolean {
        val totalDisplacement = displacement * progressMultiplier
        currentProgress = (totalDisplacement / Math.max(1f, getShiftRange())).coerceIn(0f, 1f)
        onProgressUpdated(currentProgress)
        return true
    }

    override fun onDrag(displacement: Float, event: MotionEvent): Boolean {
        return onDrag(displacement)
    }

    override fun onDrag(displacement: Float, orthogonalDisplacement: Float, ev: MotionEvent): Boolean {
        return onDrag(displacement)
    }

    override fun onDragEnd(velocity: Float) {
        val isFling = detector.isFling(velocity)
        val flingToTarget = isFling && (velocity < 0 == detector.wasInitialTouchPositive())
        isGoingToTarget = flingToTarget || currentProgress > 0.5f

        val finalState = if (isGoingToTarget) targetState else currentState
        onAnimationToStateCompleted(finalState)
        detector.finishedScrolling()
    }

    protected open fun getShiftRange(): Float {
        val displayMetrics = context.resources.displayMetrics
        return displayMetrics.heightPixels.toFloat()
    }

    protected open fun onProgressUpdated(progress: Float) {
        // Concrete controllers override to drive visual animations or layout shifts
    }

    protected open fun onAnimationToStateCompleted(finalState: LauncherState) {
        currentState = finalState
        currentProgress = 0f
    }

    fun destroy() {
        launcherActivity = null
    }
}
