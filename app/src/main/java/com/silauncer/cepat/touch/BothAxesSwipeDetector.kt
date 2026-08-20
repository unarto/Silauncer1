package com.silauncer.cepat.touch

import android.content.Context
import android.graphics.PointF
import android.view.MotionEvent
import android.view.ViewConfiguration

/**
 * Two dimensional scroll/drag/swipe gesture detector that reports x and y displacement/velocity.
 */
class BothAxesSwipeDetector @JvmOverloads constructor(
    context: Context,
    config: ViewConfiguration = ViewConfiguration.get(context),
    private val listener: Listener,
    isRtl: Boolean = false
) : BaseSwipeDetector(context, config, isRtl) {

    companion object {
        const val DIRECTION_UP = 1 shl 0
        const val DIRECTION_RIGHT = 1 shl 1
        const val DIRECTION_DOWN = 1 shl 2
        const val DIRECTION_LEFT = 1 shl 3
    }

    private var scrollDirections = 0

    fun setDetectableScrollConditions(scrollDirectionFlags: Int, ignoreSlop: Boolean) {
        this.scrollDirections = scrollDirectionFlags
        this.ignoreSlopWhenSettling = ignoreSlop
    }

    override fun shouldScrollStart(displacement: PointF): Boolean {
        val canScrollUp = (scrollDirections and DIRECTION_UP) > 0 && displacement.y <= -touchSlop
        val canScrollRight = (scrollDirections and DIRECTION_RIGHT) > 0 && displacement.x >= touchSlop
        val canScrollDown = (scrollDirections and DIRECTION_DOWN) > 0 && displacement.y >= touchSlop
        val canScrollLeft = (scrollDirections and DIRECTION_LEFT) > 0 && displacement.x <= -touchSlop
        return canScrollUp || canScrollRight || canScrollDown || canScrollLeft
    }

    override fun reportDragStartInternal(recatch: Boolean) {
        listener.onDragStart(!recatch)
    }

    override fun reportDraggingInternal(displacement: PointF, event: MotionEvent) {
        listener.onDrag(displacement, event)
    }

    override fun reportDragEndInternal(velocity: PointF) {
        listener.onDragEnd(velocity)
    }

    interface Listener {
        fun onDragStart(start: Boolean)
        fun onDrag(displacement: PointF, motionEvent: MotionEvent): Boolean
        fun onDragEnd(velocity: PointF)
    }
}
