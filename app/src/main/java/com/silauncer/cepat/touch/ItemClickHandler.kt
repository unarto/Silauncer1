package com.silauncer.cepat.touch

import android.view.View
import com.silauncer.cepat.apps.AppActionHandler
import com.silauncer.cepat.apps.AppInfo
import com.silauncer.cepat.folder.FolderInfo

/**
 * Primary click router for workspace and all-apps items.
 */
class ItemClickHandler(
    private val actionHandler: AppActionHandler? = null,
    private val folderOpenDelegate: FolderClickHandler.FolderOpenDelegate? = null
) : View.OnClickListener {

    interface ItemClickProxy {
        fun onItemClicked(view: View)
    }

    override fun onClick(v: View) {
        if (v.windowToken == null) return

        val tag = v.tag
        when (tag) {
            is AppInfo -> {
                AppShortcutLaunchHandler.launchApp(v, tag, actionHandler)
            }
            is FolderInfo -> {
                FolderClickHandler.onClickFolderIcon(v, folderOpenDelegate)
            }
            is ItemClickProxy -> {
                tag.onItemClicked(v)
            }
        }
    }

    companion object {
        @JvmStatic
        fun handleItemClick(v: View, actionHandler: AppActionHandler? = null, folderDelegate: FolderClickHandler.FolderOpenDelegate? = null) {
            ItemClickHandler(actionHandler, folderDelegate).onClick(v)
        }
    }
}
