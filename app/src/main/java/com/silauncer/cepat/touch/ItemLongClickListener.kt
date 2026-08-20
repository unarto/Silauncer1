package com.silauncer.cepat.touch

import android.view.View
import com.silauncer.cepat.apps.AppInfo
import com.silauncer.cepat.folder.FolderInfo

/**
 * Handles item long-clicks to initiate drag-and-drop or pop up shortcut menus.
 */
class ItemLongClickListener(
    private val onStartDragListener: ((view: View, item: Any) -> Unit)? = null,
    private val onShowItemOptionsListener: ((view: View, item: Any) -> Unit)? = null
) : View.OnLongClickListener {

    override fun onLongClick(v: View): Boolean {
        val tag = v.tag ?: return false

        when (tag) {
            is AppInfo, is FolderInfo -> {
                v.cancelLongPress()
                if (onStartDragListener != null) {
                    onStartDragListener.invoke(v, tag)
                    return true
                } else if (onShowItemOptionsListener != null) {
                    onShowItemOptionsListener.invoke(v, tag)
                    return true
                }
            }
        }
        return false
    }

    companion object {
        @JvmStatic
        fun canStartDrag(isWorkspaceLocked: Boolean, isDragging: Boolean): Boolean {
            return !isWorkspaceLocked && !isDragging
        }
    }
}
