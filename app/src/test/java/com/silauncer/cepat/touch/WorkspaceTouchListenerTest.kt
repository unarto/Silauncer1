package com.silauncer.cepat.touch

import android.app.Application
import android.content.Context
import android.graphics.Rect
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE, application = Application::class)
class WorkspaceTouchListenerTest {

    private lateinit var context: Context
    private lateinit var parentContainer: TestParentView
    private lateinit var mockWorkspaceView: View
    private var isFolderOpen = false
    private var isNormalState = true
    private var optionsShowCount = 0
    private var lastOptionsX = 0f
    private var lastOptionsY = 0f

    class TestParentView(context: Context) : FrameLayout(context) {
        var parentDisallowedIntercept = false

        override fun requestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
            super.requestDisallowInterceptTouchEvent(disallowIntercept)
            parentDisallowedIntercept = disallowIntercept
        }
    }

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        parentContainer = TestParentView(context)
        mockWorkspaceView = object : View(context) {
            var lastReceivedEventAction: Int = -1

            override fun onTouchEvent(event: MotionEvent): Boolean {
                lastReceivedEventAction = event.action
                return true
            }
        }
        parentContainer.addView(mockWorkspaceView)

        isFolderOpen = false
        isNormalState = true
        optionsShowCount = 0
        lastOptionsX = 0f
        lastOptionsY = 0f
    }

    private fun createListener(
        edgeMarginPx: Int = 20,
        insets: Rect = Rect(0, 0, 0, 0)
    ): WorkspaceTouchListener {
        return WorkspaceTouchListener(
            workspaceView = mockWorkspaceView,
            isFolderOpenProvider = { isFolderOpen },
            isNormalStateProvider = { isNormalState },
            edgeMarginPxProvider = { edgeMarginPx },
            insetsProvider = { insets },
            onShowOptions = { x, y ->
                optionsShowCount++
                lastOptionsX = x
                lastOptionsY = y
            }
        )
    }

    @Test
    fun testInitialStateIsCancelled() {
        val listener = createListener()
        assertEquals(WorkspaceTouchListener.STATE_CANCELLED, listener.longPressState)
    }

    @Test
    fun testActionDownSetsRequestedStateCenterTouch() {
        val listener = createListener()
        mockWorkspaceView.layout(0, 0, 1000, 2000)

        val now = SystemClock.uptimeMillis()
        val downEvent = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, 500f, 1000f, 0)

        val handled = listener.onTouch(mockWorkspaceView, downEvent)

        assertTrue(handled)
        assertEquals(WorkspaceTouchListener.STATE_REQUESTED, listener.longPressState)
        assertEquals(500f, listener.touchDownPoint.x)
        assertEquals(1000f, listener.touchDownPoint.y)
    }

    @Test
    fun testEdgeInsetGuardPreventsLongPressNearEdges() {
        val listener = createListener(edgeMarginPx = 50)
        mockWorkspaceView.layout(0, 0, 1000, 2000)

        val now = SystemClock.uptimeMillis()
        // Touch near left edge (x = 10, inside 50px edge margin)
        val edgeEvent = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, 10f, 1000f, 0)

        val handled = listener.onTouch(mockWorkspaceView, edgeEvent)

        assertTrue(handled)
        // Should remain CANCELLED because touch is inside edge margin
        assertEquals(WorkspaceTouchListener.STATE_CANCELLED, listener.longPressState)
    }

    @Test
    fun testFloatingViewGuardDisablesLongPressWhenFolderIsOpen() {
        isFolderOpen = true
        val listener = createListener()
        mockWorkspaceView.layout(0, 0, 1000, 2000)

        val now = SystemClock.uptimeMillis()
        val downEvent = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, 500f, 1000f, 0)

        listener.onTouch(mockWorkspaceView, downEvent)

        assertEquals(WorkspaceTouchListener.STATE_CANCELLED, listener.longPressState)
        assertFalse(listener.canHandleLongPress())
    }

    @Test
    fun testMoveExceedingTouchSlopCancelsLongPress() {
        val listener = createListener()
        mockWorkspaceView.layout(0, 0, 1000, 2000)

        val now = SystemClock.uptimeMillis()
        val downEvent = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, 500f, 1000f, 0)
        listener.onTouch(mockWorkspaceView, downEvent)

        assertEquals(WorkspaceTouchListener.STATE_REQUESTED, listener.longPressState)

        // Movement > 2 * touchSlop
        val moveEvent = MotionEvent.obtain(now, now + 50, MotionEvent.ACTION_MOVE, 700f, 1000f, 0)
        listener.onTouch(mockWorkspaceView, moveEvent)

        assertEquals(WorkspaceTouchListener.STATE_CANCELLED, listener.longPressState)
    }

    @Test
    fun testLongPressTriggersMenuAndTransitionsToPendingAndCompleted() {
        val listener = createListener()
        mockWorkspaceView.layout(0, 0, 1000, 2000)

        val now = SystemClock.uptimeMillis()
        val downEvent = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, 500f, 1000f, 0)
        listener.onTouch(mockWorkspaceView, downEvent)

        assertEquals(WorkspaceTouchListener.STATE_REQUESTED, listener.longPressState)

        // Trigger long press gesture
        listener.onLongPress(downEvent)

        // Long press triggers options and sets state to PENDING_PARENT_INFORM
        assertEquals(1, optionsShowCount)
        assertEquals(500f, lastOptionsX)
        assertEquals(1000f, lastOptionsY)
        assertTrue(parentContainer.parentDisallowedIntercept)
        assertEquals(WorkspaceTouchListener.STATE_PENDING_PARENT_INFORM, listener.longPressState)

        // Next motion event (e.g. MOVE or UP) sends synthesized ACTION_CANCEL to workspace and sets COMPLETED
        val moveEvent = MotionEvent.obtain(now, now + 100, MotionEvent.ACTION_MOVE, 505f, 1005f, 0)
        val handled = listener.onTouch(mockWorkspaceView, moveEvent)

        assertTrue(handled)
        assertEquals(WorkspaceTouchListener.STATE_COMPLETED, listener.longPressState)
    }
}
