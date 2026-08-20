package com.silauncer.cepat.touch

import android.graphics.Rect
import android.graphics.RectF
import android.view.MotionEvent
import android.view.Surface
import android.view.VelocityTracker
import android.view.View

/**
 * Concrete Implementation of [PagedOrientationHandler] for Portrait screen orientation.
 */
class PortraitPagedViewHandler : PagedOrientationHandler {

    override fun <T> getPrimaryValue(x: T, y: T): T = x
    override fun <T> getSecondaryValue(x: T, y: T): T = y

    override fun getPrimaryValue(x: Int, y: Int): Int = x
    override fun getSecondaryValue(x: Int, y: Int): Int = y

    override fun getPrimaryValue(x: Float, y: Float): Float = x
    override fun getSecondaryValue(x: Float, y: Float): Float = y

    override fun isLayoutNaturalToLauncher(): Boolean = true

    override fun <T> setPrimary(target: T, action: PagedOrientationHandler.Int2DAction<T>, param: Int) {
        action.call(target, param, 0)
    }

    override fun <T> setPrimary(target: T, action: PagedOrientationHandler.Float2DAction<T>, param: Float) {
        action.call(target, param, 0f)
    }

    override fun <T> setSecondary(target: T, action: PagedOrientationHandler.Float2DAction<T>, param: Float) {
        action.call(target, 0f, param)
    }

    override fun <T> set(target: T, action: PagedOrientationHandler.Int2DAction<T>, primaryParam: Int, secondaryParam: Int) {
        action.call(target, primaryParam, secondaryParam)
    }

    override fun getPrimaryDirection(event: MotionEvent, pointerIndex: Int): Float = event.getX(pointerIndex)

    override fun getPrimaryVelocity(velocityTracker: VelocityTracker, pointerId: Int): Float = velocityTracker.getXVelocity(pointerId)

    override fun getMeasuredSize(view: View): Int = view.measuredWidth

    override fun getPrimarySize(view: View): Int = view.width

    override fun getPrimarySize(rect: RectF): Float = rect.width()

    override fun getStart(rect: RectF): Float = rect.left

    override fun getEnd(rect: RectF): Float = rect.right

    override fun getSecondaryDimension(view: View): Int = view.height

    override fun getPrimaryScroll(view: View): Int = view.scrollX

    override fun getPrimaryScale(view: View): Float = view.scaleX

    override fun getDegreesRotated(): Float = 0f

    override fun getRotation(): Int = Surface.ROTATION_0

    override fun getChildStart(view: View): Int = view.left

    override fun getCenterForPage(view: View, insets: Rect): Int {
        return (view.paddingTop + view.measuredHeight + insets.top - insets.bottom - view.paddingBottom) / 2
    }

    override fun getScrollOffsetStart(view: View, insets: Rect): Int = insets.left + view.paddingLeft

    override fun getScrollOffsetEnd(view: View, insets: Rect): Int = view.width - view.paddingRight - insets.right

    override fun getUpDownSwipeDirection(): SingleAxisSwipeDetector.Direction = SingleAxisSwipeDetector.VERTICAL

    override fun getUpDirection(isRtl: Boolean): Int = SingleAxisSwipeDetector.DIRECTION_POSITIVE

    override fun isGoingUp(displacement: Float, isRtl: Boolean): Boolean = displacement < 0

    override fun getTaskDragDisplacementFactor(isRtl: Boolean): Int = 1

    override fun getChildBounds(child: View, childStart: Int, pageCenter: Int, layoutChild: Boolean): PagedOrientationHandler.ChildBounds {
        val childWidth = child.measuredWidth
        val childRight = childStart + childWidth
        val childHeight = child.measuredHeight
        val childTop = pageCenter - childHeight / 2
        if (layoutChild) {
            child.layout(childStart, childTop, childRight, childTop + childHeight)
        }
        return PagedOrientationHandler.ChildBounds(childWidth, childHeight, childRight, childTop)
    }
}
