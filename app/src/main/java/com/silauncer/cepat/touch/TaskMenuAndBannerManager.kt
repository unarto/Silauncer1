package com.silauncer.cepat.touch

import android.graphics.drawable.Drawable
import android.util.Pair
import android.view.View
import android.widget.LinearLayout
import com.silauncer.cepat.deviceprofile.DeviceProfile

/**
 * Single Responsibility: Manages orientation-specific layout rules for Task Option Menus
 * and Digital Wellbeing Banners (DWB).
 */
object TaskMenuAndBannerManager {

    /**
     * Configures TaskMenuView option layout orientation and dividers based on device profile.
     */
    @JvmStatic
    fun setTaskOptionsMenuLayoutOrientation(
        deviceProfile: DeviceProfile,
        taskMenuLayout: LinearLayout,
        dividerSpacing: Int,
        dividerDrawable: Drawable?
    ) {
        taskMenuLayout.orientation = LinearLayout.VERTICAL
        dividerDrawable?.setBounds(0, 0, 0, dividerSpacing)
        taskMenuLayout.dividerDrawable = dividerDrawable
    }

    /**
     * Sets LayoutParams for individual option items in TaskMenuView.
     */
    @JvmStatic
    fun setLayoutParamsForTaskMenuOptionItem(
        lp: LinearLayout.LayoutParams,
        viewGroup: LinearLayout,
        deviceProfile: DeviceProfile
    ) {
        viewGroup.orientation = LinearLayout.HORIZONTAL
        lp.width = LinearLayout.LayoutParams.MATCH_PARENT
        lp.height = LinearLayout.LayoutParams.WRAP_CONTENT
    }

    /**
     * Calculates translation offsets for placing Digital Wellbeing Banner over task thumbnail.
     */
    @JvmStatic
    fun getDwbLayoutTranslations(
        taskViewWidth: Int,
        taskViewHeight: Int,
        deviceProfile: DeviceProfile,
        banner: View
    ): Pair<Float, Float> {
        banner.pivotX = 0f
        banner.pivotY = 0f
        banner.rotation = 0f
        return Pair(0f, 0f)
    }
}
