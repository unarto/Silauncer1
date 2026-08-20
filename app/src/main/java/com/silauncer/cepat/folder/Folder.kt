package com.silauncer.cepat.folder

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.Rect
import android.text.Editable
import android.text.TextWatcher
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.silauncer.cepat.R
import com.silauncer.cepat.apps.AppInfo
import com.silauncer.cepat.cache.IconLoader
import com.silauncer.cepat.deviceprofile.DeviceProfile

/**
 * Folder
 *
 * Single Responsibility:
 * Overlay / Modal UI container saat folder dibuka.
 * Menangani animasi pembukaan/penutupan, pengeditan judul folder,
 * rendering item aplikasi, serta deteksi gestur Drag-Out keluar dari batas modal.
 */
class Folder @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr), FolderInfo.FolderListener {

    private val scrimView: FrameLayout
    private val cardContainer: View
    private val titleEditText: EditText
    private val itemsRecyclerView: RecyclerView

    private var folderInfo: FolderInfo? = null
    private var iconLoader: IconLoader? = null
    private var onAppClickListener: ((AppInfo) -> Unit)? = null
    private var onDragOutListener: ((AppInfo, FolderInfo, Float, Float) -> Unit)? = null
    private var onCloseListener: (() -> Unit)? = null

    private var isAnimating = false
    var isOpen = false
        private set

    // Drag-out tracking state
    private var isDraggingItem = false
    private var hasExitedFolder = false
    private var activeDragApp: AppInfo? = null
    private val dragOutThreshold: Float = context.resources.getDimension(R.dimen.folder_drag_out_threshold)

    init {
        LayoutInflater.from(context).inflate(R.layout.view_folder_modal, this, true)

        scrimView = findViewById(R.id.folder_overlay_scrim)
        cardContainer = findViewById(R.id.folder_card_container)
        titleEditText = findViewById(R.id.folder_title_edit)
        itemsRecyclerView = findViewById(R.id.folder_items_grid)

        // Tutup saat menyentuh background scrim
        scrimView.setOnClickListener {
            close()
        }

        // Konsumsi klik pada card container
        cardContainer.setOnClickListener {
            // consume touch event
        }

        // Listener untuk pengeditan nama folder
        titleEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                folderInfo?.setTitle(s?.toString()?.trim() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        titleEditText.setOnEditorActionListener { v, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_DONE ||
                (event != null && event.keyCode == KeyEvent.KEYCODE_ENTER)
            ) {
                hideKeyboard(v)
                v.clearFocus()
                true
            } else {
                false
            }
        }
    }

    /**
     * Membuka modal folder dan menampilkannya di atas parent ViewGroup (root launcher).
     */
    fun show(
        parent: ViewGroup,
        info: FolderInfo,
        loader: IconLoader,
        deviceProfile: DeviceProfile? = null,
        onAppClick: (AppInfo) -> Unit,
        onDragOut: ((AppInfo, FolderInfo, Float, Float) -> Unit)? = null,
        onClose: () -> Unit = {}
    ) {
        if (isOpen || isAnimating) return

        folderInfo?.removeListener(this)

        this.folderInfo = info
        this.iconLoader = loader
        this.onAppClickListener = onAppClick
        this.onDragOutListener = onDragOut
        this.onCloseListener = onClose

        info.addListener(this)

        // Update Judul
        titleEditText.setText(info.title)

        // Setup Grid Layout Manager
        val columns = resources.getInteger(R.integer.folder_modal_grid_columns)
        itemsRecyclerView.layoutManager = GridLayoutManager(context, columns)

        val itemIconSizePx = resources.getDimensionPixelSize(R.dimen.folder_modal_item_icon_size)
        val itemLabelSizeSp = resources.getDimension(R.dimen.folder_modal_item_label_size) / resources.displayMetrics.scaledDensity

        val adapter = FolderItemAdapter(
            items = info.getItems(),
            iconLoader = loader,
            iconSizePx = itemIconSizePx,
            labelSizeSp = itemLabelSizeSp,
            onClick = { app ->
                close(animate = false)
                onAppClickListener?.invoke(app)
            },
            onItemLongClick = { app, itemView ->
                startDragOutTracking(app, itemView)
            }
        )
        itemsRecyclerView.adapter = adapter

        if (this.parent == null) {
            parent.addView(this, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        }

        visibility = View.VISIBLE
        cardContainer.visibility = View.VISIBLE
        scrimView.visibility = View.VISIBLE
        isDraggingItem = false
        hasExitedFolder = false
        activeDragApp = null
        isOpen = true
        animateOpen()
    }

    private fun startDragOutTracking(app: AppInfo, itemView: View) {
        itemView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        isDraggingItem = true
        hasExitedFolder = false
        activeDragApp = app
        itemsRecyclerView.requestDisallowInterceptTouchEvent(true)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (isDraggingItem && activeDragApp != null) {
            when (ev.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    if (!hasExitedFolder) {
                        val rect = Rect()
                        cardContainer.getHitRect(rect)
                        // Perluas batas card container sebesar dragOutThreshold
                        rect.inset(-dragOutThreshold.toInt(), -dragOutThreshold.toInt())

                        if (!rect.contains(ev.x.toInt(), ev.y.toInt())) {
                            hasExitedFolder = true
                            onDragExit(ev.rawX, ev.rawY)
                        }
                    }
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    val draggedApp = activeDragApp
                    val currentInfo = folderInfo
                    val exited = hasExitedFolder
                    val dropX = ev.rawX
                    val dropY = ev.rawY

                    isDraggingItem = false
                    activeDragApp = null
                    hasExitedFolder = false

                    if (exited && draggedApp != null && currentInfo != null) {
                        onDragOutListener?.invoke(draggedApp, currentInfo, dropX, dropY)
                    }
                    completeClose()
                    return true
                }
                MotionEvent.ACTION_CANCEL -> {
                    isDraggingItem = false
                    activeDragApp = null
                    hasExitedFolder = false
                    completeClose()
                    return true
                }
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    /**
     * Penanganan event DragExit (Menirukan AOSP Folder.java onDragExit)
     * Deteksi saat kursor drag keluar dari bounds Folder modal:
     * Sembunyikan UI overlay Folder modal agar Workspace terlihat tanpa membatalkan drag shadow.
     */
    fun onDragExit(rawX: Float, rawY: Float) {
        hasExitedFolder = true
        cardContainer.visibility = View.INVISIBLE
        scrimView.visibility = View.INVISIBLE

        // Jika dipanggil secara terpisah tanpa aliran touch active (misal programmatic/test), selesaikan drag exit
        if (!isDraggingItem && activeDragApp != null && folderInfo != null) {
            val app = activeDragApp!!
            val info = folderInfo!!
            activeDragApp = null
            completeClose()
            onDragOutListener?.invoke(app, info, rawX, rawY)
        }
    }

    /**
     * Penyelesaian exit drag pada folder (Menirukan AOSP Folder.java completeDragExit)
     * Menutup UI overlay Folder modal agar Workspace terlihat.
     */
    private fun completeDragExit() {
        close(animate = false)
    }

    /**
     * Menutup modal folder dengan animasi.
     */
    fun close(animate: Boolean = true) {
        if (!isOpen || isAnimating) return

        hideKeyboard(titleEditText)
        titleEditText.clearFocus()

        if (animate) {
            animateClose()
        } else {
            completeClose()
        }
    }

    private fun animateOpen() {
        isAnimating = true
        val duration = resources.getInteger(R.integer.folder_animation_duration_ms).toLong()

        scrimView.alpha = 0f
        cardContainer.alpha = 0f
        cardContainer.scaleX = 0.8f
        cardContainer.scaleY = 0.8f

        val scrimAnim = ObjectAnimator.ofFloat(scrimView, View.ALPHA, 0f, 1f)
        val cardAlpha = ObjectAnimator.ofFloat(cardContainer, View.ALPHA, 0f, 1f)
        val cardScaleX = ObjectAnimator.ofFloat(cardContainer, View.SCALE_X, 0.8f, 1.0f)
        val cardScaleY = ObjectAnimator.ofFloat(cardContainer, View.SCALE_Y, 0.8f, 1.0f)

        val set = AnimatorSet().apply {
            playTogether(scrimAnim, cardAlpha, cardScaleX, cardScaleY)
            this.duration = duration
            interpolator = OvershootInterpolator(1.1f)
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    isAnimating = false
                }
            })
        }
        set.start()
    }

    private fun animateClose() {
        isAnimating = true
        val duration = (resources.getInteger(R.integer.folder_animation_duration_ms) * 0.8f).toLong()

        val scrimAnim = ObjectAnimator.ofFloat(scrimView, View.ALPHA, 1f, 0f)
        val cardAlpha = ObjectAnimator.ofFloat(cardContainer, View.ALPHA, 1f, 0f)
        val cardScaleX = ObjectAnimator.ofFloat(cardContainer, View.SCALE_X, 1.0f, 0.85f)
        val cardScaleY = ObjectAnimator.ofFloat(cardContainer, View.SCALE_Y, 1.0f, 0.85f)

        val set = AnimatorSet().apply {
            playTogether(scrimAnim, cardAlpha, cardScaleX, cardScaleY)
            this.duration = duration
            interpolator = DecelerateInterpolator()
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    isAnimating = false
                    completeClose()
                }
            })
        }
        set.start()
    }

    private fun completeClose() {
        isOpen = false
        visibility = View.GONE
        (parent as? ViewGroup)?.removeView(this)

        folderInfo?.removeListener(this)
        folderInfo = null
        iconLoader = null
        onAppClickListener = null
        onDragOutListener = null

        val cb = onCloseListener
        onCloseListener = null
        cb?.invoke()
    }

    override fun onTitleChanged(newTitle: String) {
        if (titleEditText.text.toString() != newTitle) {
            titleEditText.setText(newTitle)
        }
    }

    override fun onItemsChanged() {
        val info = folderInfo ?: return
        val loader = iconLoader ?: return
        val itemIconSizePx = resources.getDimensionPixelSize(R.dimen.folder_modal_item_icon_size)
        val itemLabelSizeSp = resources.getDimension(R.dimen.folder_modal_item_label_size) / resources.displayMetrics.scaledDensity

        val adapter = FolderItemAdapter(
            items = info.getItems(),
            iconLoader = loader,
            iconSizePx = itemIconSizePx,
            labelSizeSp = itemLabelSizeSp,
            onClick = { app ->
                close(animate = false)
                onAppClickListener?.invoke(app)
            },
            onItemLongClick = { app, itemView ->
                startDragOutTracking(app, itemView)
            }
        )
        itemsRecyclerView.adapter = adapter
    }

    private fun hideKeyboard(view: View) {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(view.windowToken, 0)
    }

    /**
     * Internal Adapter untuk grid item di dalam folder modal.
     */
    private class FolderItemAdapter(
        private val items: List<AppInfo>,
        private val iconLoader: IconLoader,
        private val iconSizePx: Int,
        private val labelSizeSp: Float,
        private val onClick: (AppInfo) -> Unit,
        private val onItemLongClick: (AppInfo, View) -> Unit
    ) : RecyclerView.Adapter<FolderItemAdapter.ViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_folder_app, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(items[position])
        }

        override fun getItemCount(): Int = items.size

        inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val iconView: ImageView = itemView.findViewById(R.id.folder_item_icon)
            private val nameView: TextView = itemView.findViewById(R.id.folder_item_name)

            fun bind(app: AppInfo) {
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

                nameView.text = app.name
                nameView.textSize = labelSizeSp

                itemView.setOnClickListener { onClick(app) }
                itemView.setOnLongClickListener {
                    onItemLongClick(app, itemView)
                    true
                }
            }
        }
    }
}
