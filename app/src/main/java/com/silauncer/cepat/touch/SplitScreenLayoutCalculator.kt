package com.silauncer.cepat.touch

import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.RectF
import android.view.View
import com.silauncer.cepat.deviceprofile.DeviceProfile

/**
 * Single Responsibility: Calculates bounds, icon parameters, and placeholder dimensions
 * for Split Screen layouts in Overview / PagedView.
 */
object SplitScreenLayoutCalculator {

    const val STAGE_POSITION_TOP_OR_LEFT = 0
    const val STAGE_POSITION_BOTTOM_OR_RIGHT = 1

    /**
     * Calculates the initial placeholder bounds for split screen staging.
     */
    @JvmStatic
    fun getInitialSplitPlaceholderBounds(
        placeholderHeight: Int,
        placeholderInset: Int,
        dp: DeviceProfile,
        stagePosition: Int,
        out: Rect
    ) {
        val screenWidth = dp.widthPx
        val screenHeight = dp.heightPx
        val pinToRight = stagePosition == STAGE_POSITION_BOTTOM_OR_RIGHT

        out.set(0, 0, screenWidth, placeholderHeight)
        if (!dp.isLandscape) {
            out.inset(placeholderInset, 0)
            val totalHeight = (0.5f * screenHeight * (screenWidth - 2 * placeholderInset) / screenWidth).toInt()
            out.top -= (totalHeight - placeholderHeight)
            return
        }

        val matrix = Matrix()
        val rectF = RectF(out)
        matrix.postRotate(if (pinToRight) 90f else 270f)
        matrix.postTranslate(if (pinToRight) screenWidth.toFloat() else 0f, if (pinToRight) 0f else screenWidth.toFloat())
        matrix.mapRect(rectF)
        rectF.inset(0f, placeholderInset.toFloat())
        rectF.roundOut(out)
    }

    /**
     * Calculates final split placeholder bounds for both top/left and bottom/right views.
     */
    @JvmStatic
    fun getFinalSplitPlaceholderBounds(
        splitDividerSize: Int,
        dp: DeviceProfile,
        stagePosition: Int,
        out1: Rect,
        out2: Rect
    ) {
        val screenHeight = dp.heightPx
        val screenWidth = dp.widthPx
        out1.set(0, 0, screenWidth, screenHeight / 2 - splitDividerSize)
        out2.set(0, screenHeight / 2 + splitDividerSize, screenWidth, screenHeight)
    }

    /**
     * Updates placement and parameters for icons on split screen views.
     */
    @JvmStatic
    fun updateSplitIconParams(
        out: View,
        onScreenRectCenterX: Float,
        onScreenRectCenterY: Float,
        fullscreenScaleX: Float,
        fullscreenScaleY: Float,
        drawableWidth: Int,
        drawableHeight: Int,
        dp: DeviceProfile,
        stagePosition: Int
    ) {
        val scaleX = if (fullscreenScaleX != 0f) fullscreenScaleX else 1f
        val scaleY = if (fullscreenScaleY != 0f) fullscreenScaleY else 1f
        out.x = onScreenRectCenterX / scaleX - drawableWidth / 2f
        out.y = onScreenRectCenterY / scaleY - drawableHeight / 2f
    }
}
