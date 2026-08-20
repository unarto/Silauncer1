package com.silauncer.cepat.touch

import android.view.View
import com.silauncer.cepat.folder.FolderIcon
import com.silauncer.cepat.folder.FolderInfo

/**
 * Handles clicks specifically on Folder icons in Workspace or All Apps.
 */
object FolderClickHandler {

    interface FolderOpenDelegate {
        fun openFolder(folderInfo: FolderInfo, folderIconView: View)
    }

    @JvmStatic
    fun onClickFolderIcon(view: View, delegate: FolderOpenDelegate? = null) {
        val folderInfo = view.getTag() as? FolderInfo
        if (folderInfo != null) {
            delegate?.openFolder(folderInfo, view)
        } else if (view is FolderIcon) {
            val info = view.getFolderInfo()
            if (info != null) {
                delegate?.openFolder(info, view)
            }
        }
    }
}
