package com.silauncer.cepat.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.silauncer.cepat.R
import com.silauncer.cepat.apps.AppInfo
import com.silauncer.cepat.cache.IconLoader
import com.silauncer.cepat.folder.FolderIcon
import com.silauncer.cepat.folder.FolderInfo
import com.silauncer.cepat.launcher.LauncherItem
import kotlinx.coroutines.CoroutineScope

class AppAdapter(
    private val coroutineScope: CoroutineScope,
    private var iconSizePx: Int,
    private var showAppLabel: Boolean,
    private var labelSizeSp: Float,
    private var iconSpacingPx: Int,
    private var gridRows: Int,
    private val onClick: (AppInfo) -> Unit,
    private val onFolderClick: (FolderInfo) -> Unit = {}
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val items = mutableListOf<LauncherItem>()
    private val iconLoader = IconLoader(coroutineScope)
    private var recyclerView: RecyclerView? = null
    private var lastHeight = 0

    private val layoutListener = ViewTreeObserver.OnGlobalLayoutListener {
        val rv = recyclerView ?: return@OnGlobalLayoutListener
        val newHeight = rv.measuredHeight
        if (newHeight > 0 && newHeight != lastHeight) {
            lastHeight = newHeight
            rv.post {
                if (recyclerView != null) {
                    notifyDataSetChanged()
                }
            }
        }
    }

    override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
        super.onAttachedToRecyclerView(recyclerView)
        this.recyclerView = recyclerView
        recyclerView.viewTreeObserver.addOnGlobalLayoutListener(layoutListener)
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        super.onDetachedFromRecyclerView(recyclerView)
        recyclerView.viewTreeObserver.removeOnGlobalLayoutListener(layoutListener)
        this.recyclerView = null
    }

    override fun getItemViewType(position: Int): Int {
        return when (items[position]) {
            is LauncherItem.App -> VIEW_TYPE_APP
            is LauncherItem.Folder -> VIEW_TYPE_FOLDER
        }
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        super.onViewRecycled(holder)
        when (holder) {
            is AppViewHolder -> holder.unbind()
            is FolderViewHolder -> holder.unbind()
        }
    }

    fun submitList(newApps: List<AppInfo>) {
        val launcherItems = newApps.map { LauncherItem.App(it) }
        submitLauncherItems(launcherItems)
    }

    fun submitLauncherItems(newItems: List<LauncherItem>) {
        val oldSnapshot = ArrayList(items)
        val newSnapshot = ArrayList(newItems)
        val diffResult = DiffUtil.calculateDiff(LauncherItemDiffCallback(oldSnapshot, newSnapshot))
        items.clear()
        items.addAll(newItems)
        diffResult.dispatchUpdatesTo(this)
    }

    fun moveItem(fromPosition: Int, toPosition: Int) {
        if (fromPosition < 0 || toPosition < 0 || fromPosition >= items.size || toPosition >= items.size) return
        val item = items.removeAt(fromPosition)
        items.add(toPosition, item)
        notifyItemMoved(fromPosition, toPosition)
    }

    /**
     * Membuat folder baru dari [sourcePosition] (item yang di-drag) ke [targetPosition] (item di workspace).
     */
    fun createFolderAt(targetPosition: Int, sourcePosition: Int, folderTitle: String = ""): FolderInfo? {
        if (targetPosition < 0 || sourcePosition < 0 ||
            targetPosition >= items.size || sourcePosition >= items.size ||
            targetPosition == sourcePosition
        ) {
            return null
        }

        val targetItem = items[targetPosition]
        val sourceItem = items[sourcePosition]

        val targetApp = when (targetItem) {
            is LauncherItem.App -> targetItem.appInfo
            is LauncherItem.Folder -> null
        }
        val sourceApp = when (sourceItem) {
            is LauncherItem.App -> sourceItem.appInfo
            is LauncherItem.Folder -> null
        }

        if (targetApp != null && sourceApp != null) {
            val folderInfo = FolderInfo(
                initialTitle = folderTitle,
                initialContents = listOf(targetApp, sourceApp)
            )

            // Ganti targetItem dengan Folder
            items[targetPosition] = LauncherItem.Folder(folderInfo)
            // Hapus sourceItem
            items.removeAt(sourcePosition)

            notifyItemChanged(targetPosition)
            notifyItemRemoved(sourcePosition)
            return folderInfo
        } else if (targetItem is LauncherItem.Folder && sourceApp != null) {
            targetItem.folderInfo.add(sourceApp)
            items.removeAt(sourcePosition)
            notifyItemChanged(targetPosition)
            notifyItemRemoved(sourcePosition)
            return targetItem.folderInfo
        }

        return null
    }

    /**
     * Memindahkan aplikasi dari dalam folder ke posisi tertentu di Workspace (Drag-Out)
     * dan secara otomatis membubarkan folder (Auto-Dissolve) jika sisa item di dalam folder <= 1.
     */
    fun removeAppFromFolderAndPlaceOnWorkspace(
        folderInfo: FolderInfo,
        app: AppInfo,
        targetWorkspacePosition: Int
    ): Boolean {
        val removed = folderInfo.remove(app)
        if (!removed) return false

        val insertPos = targetWorkspacePosition.coerceIn(0, items.size)
        items.add(insertPos, LauncherItem.App(app))
        notifyItemInserted(insertPos)

        // Periksa apakah folder perlu di-dissolve otomatis
        dissolveFolderIfNecessary(folderInfo)
        return true
    }

    /**
     * Memeriksa kondisi Auto-Dissolve / Cleanup Folder:
     * - Jika sisa 1 item: Folder dibubarkan dan digantikan oleh ikon aplikasi tunggal.
     * - Jika sisa 0 item: Folder dihapus sepenuhnya dari grid workspace.
     */
    fun dissolveFolderIfNecessary(folderInfo: FolderInfo): Boolean {
        if (!folderInfo.shouldAutoDissolve()) return false

        val folderPos = items.indexOfFirst {
            (it as? LauncherItem.Folder)?.folderInfo?.id == folderInfo.id
        }
        if (folderPos == -1) return false

        val remainingApp = folderInfo.getSingleRemainingApp()
        if (remainingApp != null) {
            items[folderPos] = LauncherItem.App(remainingApp)
            notifyItemChanged(folderPos)
        } else {
            items.removeAt(folderPos)
            notifyItemRemoved(folderPos)
        }
        return true
    }

    /**
     * Menambahkan item aplikasi ke posisi tertentu pada workspace.
     */
    fun insertAppAt(position: Int, app: AppInfo) {
        val insertPos = position.coerceIn(0, items.size)
        items.add(insertPos, LauncherItem.App(app))
        notifyItemInserted(insertPos)
    }

    fun getItems(): List<AppInfo> {
        val list = mutableListOf<AppInfo>()
        for (item in items) {
            when (item) {
                is LauncherItem.App -> list.add(item.appInfo)
                is LauncherItem.Folder -> list.addAll(item.folderInfo.getItems())
            }
        }
        return list
    }

    fun getLauncherItems(): List<LauncherItem> = items

    fun getItem(position: Int): LauncherItem? {
        return if (position in 0 until items.size) items[position] else null
    }

    fun updateConfig(
        newIconSizePx: Int,
        newShowLabel: Boolean,
        newLabelSizeSp: Float,
        newIconSpacingPx: Int,
        newGridRows: Int
    ) {
        var changed = false
        if (iconSizePx != newIconSizePx) {
            iconSizePx = newIconSizePx
            changed = true
        }
        if (showAppLabel != newShowLabel) {
            showAppLabel = newShowLabel
            changed = true
        }
        if (labelSizeSp != newLabelSizeSp) {
            labelSizeSp = newLabelSizeSp
            changed = true
        }
        if (iconSpacingPx != newIconSpacingPx) {
            iconSpacingPx = newIconSpacingPx
            changed = true
        }
        if (gridRows != newGridRows) {
            gridRows = newGridRows
            changed = true
        }
        if (changed) {
            notifyDataSetChanged()
        }
    }

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            VIEW_TYPE_FOLDER -> {
                val folderIcon = FolderIcon(parent.context)
                folderIcon.layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                FolderViewHolder(folderIcon)
            }
            else -> {
                val view = LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false)
                AppViewHolder(view)
            }
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is LauncherItem.App -> (holder as AppViewHolder).bind(item.appInfo)
            is LauncherItem.Folder -> (holder as FolderViewHolder).bind(item.folderInfo)
        }
    }

    inner class AppViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val iconView: ImageView = itemView.findViewById(R.id.app_icon)
        private val nameView: TextView = itemView.findViewById(R.id.app_name)

        fun bind(app: AppInfo) {
            itemView.setPadding(iconSpacingPx, iconSpacingPx, iconSpacingPx, iconSpacingPx)

            if (iconView.layoutParams.width != iconSizePx || iconView.layoutParams.height != iconSizePx) {
                iconView.layoutParams = iconView.layoutParams.apply {
                    width = iconSizePx
                    height = iconSizePx
                }
            }

            val currentCacheKey = app.cacheKey
            iconView.tag = currentCacheKey
            iconLoader.loadIconAsync(itemView.context, app, iconSizePx) { drawable, loadedKey ->
                if (iconView.tag == loadedKey) {
                    iconView.setImageDrawable(drawable)
                }
            }

            if (showAppLabel) {
                nameView.visibility = View.VISIBLE
                nameView.text = app.name
                nameView.textSize = labelSizeSp
            } else {
                nameView.visibility = View.GONE
            }

            itemView.setOnClickListener { onClick(app) }
        }

        fun unbind() {
            iconView.tag = null
            iconView.setImageDrawable(null)
            itemView.setOnClickListener(null)
        }
    }

    inner class FolderViewHolder(val folderIcon: FolderIcon) : RecyclerView.ViewHolder(folderIcon) {
        fun bind(folderInfo: FolderInfo) {
            folderIcon.bind(
                info = folderInfo,
                loader = iconLoader,
                deviceProfile = null,
                showAppLabel = showAppLabel,
                labelSizeSp = labelSizeSp,
                iconSpacingPx = iconSpacingPx,
                onClick = { info -> onFolderClick(info) }
            )
        }

        fun unbind() {
            folderIcon.unbind()
        }
    }

    companion object {
        const val VIEW_TYPE_APP = 1
        const val VIEW_TYPE_FOLDER = 2
    }
}

class LauncherItemDiffCallback(
    private val oldList: List<LauncherItem>,
    private val newList: List<LauncherItem>
) : DiffUtil.Callback() {
    override fun getOldListSize(): Int = oldList.size
    override fun getNewListSize(): Int = newList.size

    override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
        val old = oldList[oldItemPosition]
        val new = newList[newItemPosition]
        return when {
            old is LauncherItem.App && new is LauncherItem.App ->
                old.appInfo.componentName == new.appInfo.componentName && old.appInfo.user == new.appInfo.user
            old is LauncherItem.Folder && new is LauncherItem.Folder ->
                old.folderInfo.id == new.folderInfo.id
            else -> false
        }
    }

    override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
        val old = oldList[oldItemPosition]
        val new = newList[newItemPosition]
        return when {
            old is LauncherItem.App && new is LauncherItem.App -> old.appInfo == new.appInfo
            old is LauncherItem.Folder && new is LauncherItem.Folder ->
                old.folderInfo.title == new.folderInfo.title && old.folderInfo.itemCount() == new.folderInfo.itemCount()
            else -> false
        }
    }
}
