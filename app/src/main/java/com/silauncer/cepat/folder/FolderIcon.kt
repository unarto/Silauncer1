package com.silauncer.cepat.folder

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.silauncer.cepat.R
import com.silauncer.cepat.cache.IconLoader
import com.silauncer.cepat.deviceprofile.DeviceProfile

/**
 * FolderIcon
 *
 * Single Responsibility:
 * Component View/Widget visual di Workspace yang menampilkan preview thumbnail
 * (grid mini 2x2 dari ikon-ikon aplikasi di dalam folder) dan title folder.
 * Menggunakan IconLoader dan dimensi dari DeviceProfile/Resources untuk rendering presisi,
 * serta mendengarkan event perubahan state pada FolderInfo.
 */
class FolderIcon @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr), FolderInfo.FolderListener {

    private val previewContainer: FrameLayout
    private val previewGrid: GridLayout
    private val previewIcons: Array<ImageView>
    private val titleView: TextView

    private var folderInfo: FolderInfo? = null
    private var iconLoader: IconLoader? = null
    private var onFolderClickListener: ((FolderInfo) -> Unit)? = null

    fun getFolderInfo(): FolderInfo? = folderInfo

    init {
        orientation = VERTICAL
        gravity = android.view.Gravity.CENTER_HORIZONTAL or android.view.Gravity.TOP
        LayoutInflater.from(context).inflate(R.layout.view_folder_icon, this, true)

        previewContainer = findViewById(R.id.folder_preview_container)
        previewGrid = findViewById(R.id.folder_preview_grid)
        previewIcons = arrayOf(
            findViewById(R.id.preview_icon_0),
            findViewById(R.id.preview_icon_1),
            findViewById(R.id.preview_icon_2),
            findViewById(R.id.preview_icon_3)
        )
        titleView = findViewById(R.id.folder_name)

        setOnClickListener {
            folderInfo?.let { info ->
                onFolderClickListener?.invoke(info)
            }
        }
    }

    /**
     * Menghubungkan FolderInfo dan konfigurasi visual ke FolderIcon.
     */
    fun bind(
        info: FolderInfo,
        loader: IconLoader,
        deviceProfile: DeviceProfile? = null,
        showAppLabel: Boolean = true,
        labelSizeSp: Float = 0f,
        iconSpacingPx: Int = 0,
        onClick: (FolderInfo) -> Unit
    ) {
        // Melepas listener lama jika ada
        folderInfo?.removeListener(this)

        this.folderInfo = info
        this.iconLoader = loader
        this.onFolderClickListener = onClick

        info.addListener(this)

        // Terapkan dimensi padding container
        if (iconSpacingPx > 0) {
            setPadding(iconSpacingPx, iconSpacingPx, iconSpacingPx, iconSpacingPx)
        }

        // Terapkan ukuran preview container dari DeviceProfile jika tersedia
        val previewSizePx = deviceProfile?.actualIconSizePx ?: resources.getDimensionPixelSize(R.dimen.folder_preview_size)
        if (previewContainer.layoutParams.width != previewSizePx || previewContainer.layoutParams.height != previewSizePx) {
            previewContainer.layoutParams = previewContainer.layoutParams.apply {
                width = previewSizePx
                height = previewSizePx
            }
        }

        // Konfigurasi Label Judul
        if (showAppLabel) {
            titleView.visibility = View.VISIBLE
            titleView.text = if (info.title.isNotBlank()) info.title else context.getString(R.string.folder_unnamed)
            if (labelSizeSp > 0f) {
                titleView.textSize = labelSizeSp
            }
        } else {
            titleView.visibility = View.GONE
        }

        // Render mini grid preview ikon
        renderPreviewThumbnails()
    }

    /**
     * Me-render hingga 4 thumbnail ikon aplikasi teratas ke dalam grid mini 2x2.
     */
    private fun renderPreviewThumbnails() {
        val info = folderInfo ?: return
        val loader = iconLoader ?: return
        val items = info.getItems()

        val miniIconSizePx = resources.getDimensionPixelSize(R.dimen.folder_preview_item_size)

        for (i in previewIcons.indices) {
            val iconView = previewIcons[i]
            if (i < items.size) {
                val app = items[i]
                iconView.visibility = View.VISIBLE
                val currentCacheKey = app.cacheKey
                iconView.tag = currentCacheKey
                loader.loadIconAsync(context, app, miniIconSizePx) { drawable, loadedKey ->
                    if (iconView.tag == loadedKey) {
                        iconView.setImageDrawable(drawable)
                    }
                }
            } else {
                iconView.tag = null
                iconView.setImageDrawable(null)
                iconView.visibility = View.INVISIBLE
            }
        }
    }

    override fun onTitleChanged(newTitle: String) {
        post {
            titleView.text = if (newTitle.isNotBlank()) newTitle else context.getString(R.string.folder_unnamed)
        }
    }

    override fun onItemsChanged() {
        post {
            renderPreviewThumbnails()
        }
    }

    /**
     * Membersihkan binding saat view di-recycle.
     */
    fun unbind() {
        folderInfo?.removeListener(this)
        folderInfo = null
        iconLoader = null
        onFolderClickListener = null
        for (iconView in previewIcons) {
            iconView.tag = null
            iconView.setImageDrawable(null)
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        folderInfo?.removeListener(this)
    }
}
