package com.silauncer.cepat.touch

import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.PointF
import android.graphics.Rect
import android.graphics.RectF
import android.util.FloatProperty
import android.util.Pair
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import com.silauncer.cepat.deviceprofile.DeviceProfile

/**
 * Interface for abstracting horizontal and vertical orientation layout calculations in PagedView.
 */
interface PagedOrientationHandler {

    fun interface Int2DAction<T> {
        fun call(target: T, x: Int, y: Int)
    }

    fun interface Float2DAction<T> {
        fun call(target: T, x: Float, y: Float)
    }

    class ChildBounds(
        @JvmField val primaryDimension: Int,
        @JvmField val secondaryDimension: Int,
        @JvmField val childPrimaryEnd: Int,
        @JvmField val childSecondaryEnd: Int
    )

    fun <T> setPrimary(target: T, action: Int2DAction<T>, param: Int)
    fun <T> setPrimary(target: T, action: Float2DAction<T>, param: Float)
    fun <T> setSecondary(target: T, action: Float2DAction<T>, param: Float)
    fun <T> set(target: T, action: Int2DAction<T>, primaryParam: Int, secondaryParam: Int)

    fun getPrimaryDirection(event: MotionEvent, pointerIndex: Int): Float
    fun getPrimaryVelocity(velocityTracker: VelocityTracker, pointerId: Int): Float
    fun getMeasuredSize(view: View): Int
    fun getPrimarySize(view: View): Int
    fun getPrimarySize(rect: RectF): Float
    fun getStart(rect: RectF): Float
    fun getEnd(rect: RectF): Float
    fun getSecondaryDimension(view: View): Int

    fun getPrimaryScroll(view: View): Int
    fun getPrimaryScale(view: View): Float
    fun getChildStart(view: View): Int
    fun getCenterForPage(view: View, insets: Rect): Int
    fun getScrollOffsetStart(view: View, insets: Rect): Int
    fun getScrollOffsetEnd(view: View, insets: Rect): Int

    fun <T> getPrimaryValue(x: T, y: T): T
    fun <T> getSecondaryValue(x: T, y: T): T
    fun getPrimaryValue(x: Int, y: Int): Int
    fun getSecondaryValue(x: Int, y: Int): Int
    fun getPrimaryValue(x: Float, y: Float): Float
    fun getSecondaryValue(x: Float, y: Float): Float

    fun isLayoutNaturalToLauncher(): Boolean
    fun getDegreesRotated(): Float
    fun getRotation(): Int

    fun getUpDownSwipeDirection(): SingleAxisSwipeDetector.Direction
    fun getUpDirection(isRtl: Boolean): Int
    fun isGoingUp(displacement: Float, isRtl: Boolean): Boolean
    fun getTaskDragDisplacementFactor(isRtl: Boolean): Int

    fun getChildBounds(child: View, childStart: Int, pageCenter: Int, layoutChild: Boolean): ChildBounds

    companion object {
        @JvmField
        val PORTRAIT: PagedOrientationHandler = PortraitPagedViewHandler()

        @JvmField
        val VIEW_SCROLL_BY: Int2DAction<View> = Int2DAction { target, x, y -> target.scrollBy(x, y) }

        @JvmField
        val VIEW_SCROLL_TO: Int2DAction<View> = Int2DAction { target, x, y -> target.scrollTo(x, y) }

        @JvmField
        val CANVAS_TRANSLATE: Float2DAction<Canvas> = Float2DAction { target, x, y -> target.translate(x, y) }

        @JvmField
        val MATRIX_POST_TRANSLATE: Float2DAction<Matrix> = Float2DAction { target, x, y -> target.postTranslate(x, y) }
    }
}
