package com.silauncer.cepat.launcher

import android.graphics.Rect
import android.view.View

/**
 * Convenience subclass in launcher package delegating to WorkspaceTouchListener.
 */
class WorkspaceTouchListener @JvmOverloads constructor(
    workspaceView: View,
    isFolderOpenProvider: (() -> Boolean)? = null,
    isNormalStateProvider: (() -> Boolean)? = null,
    edgeMarginPxProvider: (() -> Int)? = null,
    insetsProvider: (() -> Rect)? = null,
    onShowOptions: ((x: Float, y: Float) -> Unit)? = null
) : com.silauncer.cepat.touch.WorkspaceTouchListener(
    workspaceView,
    isFolderOpenProvider,
    isNormalStateProvider,
    edgeMarginPxProvider,
    insetsProvider,
    onShowOptions
)
