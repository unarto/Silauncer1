package com.silauncer.cepat.launcher

import android.content.Context
import android.graphics.Canvas
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.silauncer.cepat.apps.AppActionHandler
import com.silauncer.cepat.apps.AppInfo
import com.silauncer.cepat.folder.FolderInfo
import com.silauncer.cepat.home.AppAdapter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * GridDragAndDropHandler
 *
 * Single Responsibility:
 * Menangani interaksi gestur Drag & Drop pada Workspace Grid, mengintegrasikan
 * collision detection untuk pembentukan folder otomatis antar-ikon aplikasi,
 * serta delegasi popup shortcut / reordering.
 */
class GridDragAndDropHandler(
    context: Context,
    private val recyclerView: RecyclerView,
    private val adapter: AppAdapter,
    private val appController: LauncherAppController,
    private val actionHandler: AppActionHandler,
    private val coroutineScope: CoroutineScope
) : RecyclerView.OnItemTouchListener {

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val collisionHelper = FolderCollisionHelper(context)

    private var initialX = 0f
    private var initialY = 0f
    private var activePointerId = -1

    private var currentTarget: RecyclerView.ViewHolder? = null
    private var currentApp: AppInfo? = null

    private var hasPerformedLongPress = false
    private var isDragging = false
    private val popupHandler = PopupShortcutHandler(context, actionHandler)

    private val touchHelper: ItemTouchHelper
    private var longPressHelper: CheckLongPressHelper? = null

    private var activeFolderTarget: FolderCollisionHelper.DropTargetResult? = null
    private var dragStartPos: Int = RecyclerView.NO_POSITION

    init {
        touchHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN or ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT, 0
        ) {
            private var hasMoved = false

            override fun onSelectedChanged(viewHolder: RecyclerView.ViewHolder?, actionState: Int) {
                super.onSelectedChanged(viewHolder, actionState)
                if (actionState == ItemTouchHelper.ACTION_STATE_DRAG && viewHolder != null) {
                    dragStartPos = viewHolder.bindingAdapterPosition
                    hasMoved = false
                }
            }

            override fun onChildDraw(
                c: Canvas,
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                dX: Float,
                dY: Float,
                actionState: Int,
                isCurrentlyActive: Boolean
            ) {
                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
                if (actionState == ItemTouchHelper.ACTION_STATE_DRAG && isCurrentlyActive) {
                    val currentPos = viewHolder.bindingAdapterPosition
                    val dragCenterX = viewHolder.itemView.left + dX + viewHolder.itemView.width / 2f
                    val dragCenterY = viewHolder.itemView.top + dY + viewHolder.itemView.height / 2f

                    val target = collisionHelper.findDropTarget(recyclerView, dragCenterX, dragCenterY, currentPos)
                    activeFolderTarget = target
                    collisionHelper.updateHoverState(target)
                } else if (!isCurrentlyActive) {
                    collisionHelper.clearHover()
                }
            }

            override fun onMove(
                rv: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                // Jika sedang hover di dalam radius target folder creation, cegah auto reorder agar tidak menggeser target
                if (activeFolderTarget != null) {
                    return false
                }

                val from = viewHolder.bindingAdapterPosition
                val to = target.bindingAdapterPosition
                if (from != RecyclerView.NO_POSITION && to != RecyclerView.NO_POSITION) {
                    adapter.moveItem(from, to)
                    hasMoved = true
                    return true
                }
                return false
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {}

            override fun clearView(rv: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
                super.clearView(rv, viewHolder)

                val target = activeFolderTarget
                val sourcePos = dragStartPos

                collisionHelper.clearHover()
                activeFolderTarget = null

                if (target != null && sourcePos != RecyclerView.NO_POSITION && target.position != sourcePos) {
                    // Eksekusi Pembuatan / Penggabungan Folder
                    val folder = adapter.createFolderAt(target.position, sourcePos)
                    if (folder != null) {
                        viewHolder.itemView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        val currentItems = adapter.getItems().toList()
                        coroutineScope.launch {
                            appController.saveCustomAppOrder(currentItems)
                        }
                    }
                } else if (hasMoved) {
                    val currentItems = adapter.getItems().toList()
                    coroutineScope.launch {
                        appController.saveCustomAppOrder(currentItems)
                    }
                }

                hasMoved = false
                dragStartPos = RecyclerView.NO_POSITION
                isDragging = false
                cancelLongPress()
            }

            override fun isLongPressDragEnabled(): Boolean {
                return false
            }
        })
        touchHelper.attachToRecyclerView(recyclerView)
        recyclerView.addOnItemTouchListener(this)
    }

    private var pendingPopup = false

    private fun triggerLongPress() {
        if (currentTarget != null && currentApp != null && !hasPerformedLongPress) {
            hasPerformedLongPress = true
            currentTarget!!.itemView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            pendingPopup = true
        }
    }

    private fun cancelLongPress() {
        longPressHelper?.cancelLongPress()
        hasPerformedLongPress = false
    }

    override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
        if (isDragging) return false

        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                activePointerId = e.getPointerId(0)
                initialX = e.x
                initialY = e.y
                cancelLongPress()
                isDragging = false

                val child = rv.findChildViewUnder(e.x, e.y)
                if (child != null) {
                    currentTarget = rv.getChildViewHolder(child)
                    val pos = currentTarget?.bindingAdapterPosition ?: RecyclerView.NO_POSITION
                    if (pos != RecyclerView.NO_POSITION) {
                        val item = adapter.getItem(pos)
                        currentApp = (item as? LauncherItem.App)?.appInfo
                        if (currentApp != null) {
                            longPressHelper = CheckLongPressHelper(child, View.OnLongClickListener {
                                triggerLongPress()
                                true
                            })
                            longPressHelper?.onTouchEvent(e)
                        }
                    }
                } else {
                    currentTarget = null
                    currentApp = null
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (activePointerId == -1) return false
                val pointerIndex = e.findPointerIndex(activePointerId)
                if (pointerIndex == -1) return false

                longPressHelper?.onTouchEvent(e)

                val x = e.getX(pointerIndex)
                val y = e.getY(pointerIndex)
                val dx = abs(x - initialX)
                val dy = abs(y - initialY)

                if (dx > touchSlop || dy > touchSlop) {
                    if (hasPerformedLongPress && currentTarget != null) {
                        pendingPopup = false
                        popupHandler.dismissAppMenu()
                        isDragging = true
                        touchHelper.startDrag(currentTarget!!)
                        return true
                    } else if (!hasPerformedLongPress) {
                        cancelLongPress()
                        currentTarget = null
                        currentApp = null
                    }
                }
            }
            MotionEvent.ACTION_UP -> {
                val wasLongPress = hasPerformedLongPress
                longPressHelper?.onTouchEvent(e)
                if (pendingPopup && currentTarget != null && currentApp != null) {
                    popupHandler.showAppMenu(currentApp!!, currentTarget!!.itemView)
                }
                pendingPopup = false
                cancelLongPress()
                activePointerId = -1
                currentTarget = null
                currentApp = null
                if (wasLongPress) return true
            }
            MotionEvent.ACTION_CANCEL -> {
                longPressHelper?.onTouchEvent(e)
                pendingPopup = false
                cancelLongPress()
                activePointerId = -1
                currentTarget = null
                currentApp = null
            }
            MotionEvent.ACTION_POINTER_UP -> {
                if (e.getPointerId(e.actionIndex) == activePointerId) {
                    longPressHelper?.onTouchEvent(e)
                    cancelLongPress()
                    activePointerId = -1
                }
            }
        }

        return false
    }

    override fun onTouchEvent(rv: RecyclerView, e: MotionEvent) {}
    override fun onRequestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
        if (disallowIntercept) {
            cancelLongPress()
        }
    }

    /**
     * Menangani event Drag-Out & Drop dari Folder ke Workspace grid.
     * (Menirukan AOSP Workspace.java onDrop / acceptDrop & Folder.java replaceFolderWithFinalItem).
     *
     * Alur eksekusi AOSP:
     * 1. Terima item yang di-drop di sel/posisi workspace terdekat (findNearestWorkspacePosition).
     * 2. Hapus item dari FolderInfo.
     * 3. Jika sisa item di FolderInfo == 1, jalankan Auto-Dissolve: leburkan FolderIcon menjadi AppIcon tunggal.
     * 4. Jika sisa item == 0, hapus FolderIcon dari workspace grid.
     * 5. Simpan susunan tata letak terbaru ke MMKV (LauncherPreferences).
     */
    fun handleDragOutFromFolder(
        app: AppInfo,
        folderInfo: FolderInfo,
        rawX: Float,
        rawY: Float
    ) {
        val targetPos = collisionHelper.findNearestWorkspacePosition(recyclerView, rawX, rawY)
        val success = adapter.removeAppFromFolderAndPlaceOnWorkspace(folderInfo, app, targetPos)
        if (success) {
            recyclerView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            val currentItems = adapter.getItems().toList()
            coroutineScope.launch {
                appController.saveCustomAppOrder(currentItems)
            }
        }
    }
}
