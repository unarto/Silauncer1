package com.silauncer.cepat.folder

import android.app.Application
import android.content.ComponentName
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.silauncer.cepat.apps.AppInfo
import com.silauncer.cepat.home.AppAdapter
import com.silauncer.cepat.launcher.FolderCollisionHelper
import com.silauncer.cepat.launcher.LauncherItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE, application = Application::class)
class FolderDragOutAndDissolveTest {

    private lateinit var context: Context
    private lateinit var app1: AppInfo
    private lateinit var app2: AppInfo
    private lateinit var app3: AppInfo

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        app1 = AppInfo(
            name = "App One",
            componentName = ComponentName("com.example.app1", "com.example.app1.MainActivity"),
            packageName = "com.example.app1"
        )
        app2 = AppInfo(
            name = "App Two",
            componentName = ComponentName("com.example.app2", "com.example.app2.MainActivity"),
            packageName = "com.example.app2"
        )
        app3 = AppInfo(
            name = "App Three",
            componentName = ComponentName("com.example.app3", "com.example.app3.MainActivity"),
            packageName = "com.example.app3"
        )
    }

    @Test
    fun testFolderInfoShouldAutoDissolveCondition() {
        val folder = FolderInfo(initialTitle = "Games", initialContents = listOf(app1, app2, app3))
        assertFalse(folder.shouldAutoDissolve())
        assertNull(folder.getSingleRemainingApp())

        folder.remove(app3)
        assertEquals(2, folder.itemCount())
        assertFalse(folder.shouldAutoDissolve())
        assertNull(folder.getSingleRemainingApp())

        folder.remove(app2)
        assertEquals(1, folder.itemCount())
        assertTrue(folder.shouldAutoDissolve())
        assertEquals(app1, folder.getSingleRemainingApp())

        folder.remove(app1)
        assertEquals(0, folder.itemCount())
        assertTrue(folder.shouldAutoDissolve())
        assertNull(folder.getSingleRemainingApp())
    }

    @Test
    fun testDragOutFromTwoItemFolderTriggersAutoDissolve() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val adapter = AppAdapter(
            coroutineScope = scope,
            iconSizePx = 48,
            showAppLabel = true,
            labelSizeSp = 10f,
            iconSpacingPx = 4,
            gridRows = 6,
            onClick = {}
        )

        val folderInfo = FolderInfo(initialTitle = "Work", initialContents = listOf(app1, app2))
        adapter.submitLauncherItems(listOf(LauncherItem.Folder(folderInfo), LauncherItem.App(app3)))
        assertEquals(2, adapter.itemCount)

        // Drag app2 out of folder to workspace position 1
        val success = adapter.removeAppFromFolderAndPlaceOnWorkspace(
            folderInfo = folderInfo,
            app = app2,
            targetWorkspacePosition = 1
        )

        assertTrue(success)
        // After drag-out: folder had 2 items -> 1 item left -> auto-dissolves into App(app1)
        // Adapter should contain: [App(app1), App(app2), App(app3)]
        assertEquals(3, adapter.itemCount)

        val item0 = adapter.getItem(0)
        assertTrue(item0 is LauncherItem.App)
        assertEquals(app1, (item0 as LauncherItem.App).appInfo)

        val item1 = adapter.getItem(1)
        assertTrue(item1 is LauncherItem.App)
        assertEquals(app2, (item1 as LauncherItem.App).appInfo)

        val item2 = adapter.getItem(2)
        assertTrue(item2 is LauncherItem.App)
        assertEquals(app3, (item2 as LauncherItem.App).appInfo)
    }

    @Test
    fun testDragOutFromThreeItemFolderPreservesFolder() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val adapter = AppAdapter(
            coroutineScope = scope,
            iconSizePx = 48,
            showAppLabel = true,
            labelSizeSp = 10f,
            iconSpacingPx = 4,
            gridRows = 6,
            onClick = {}
        )

        val folderInfo = FolderInfo(initialTitle = "Tools", initialContents = listOf(app1, app2, app3))
        adapter.submitLauncherItems(listOf(LauncherItem.Folder(folderInfo)))
        assertEquals(1, adapter.itemCount)

        // Drag out app3 to workspace position 1
        val success = adapter.removeAppFromFolderAndPlaceOnWorkspace(
            folderInfo = folderInfo,
            app = app3,
            targetWorkspacePosition = 1
        )

        assertTrue(success)
        assertEquals(2, adapter.itemCount)

        val item0 = adapter.getItem(0)
        assertTrue(item0 is LauncherItem.Folder)
        assertEquals(2, (item0 as LauncherItem.Folder).folderInfo.itemCount())
        assertEquals(listOf(app1, app2), (item0 as LauncherItem.Folder).folderInfo.getItems())

        val item1 = adapter.getItem(1)
        assertTrue(item1 is LauncherItem.App)
        assertEquals(app3, (item1 as LauncherItem.App).appInfo)
    }

    @Test
    fun testAutoDissolveEmptyFolderRemovesFolderFromWorkspace() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val adapter = AppAdapter(
            coroutineScope = scope,
            iconSizePx = 48,
            showAppLabel = true,
            labelSizeSp = 10f,
            iconSpacingPx = 4,
            gridRows = 6,
            onClick = {}
        )

        val folderInfo = FolderInfo(initialTitle = "EmptySoon", initialContents = listOf(app1))
        adapter.submitLauncherItems(listOf(LauncherItem.Folder(folderInfo), LauncherItem.App(app2)))
        assertEquals(2, adapter.itemCount)

        // Drag out the only item (app1)
        val success = adapter.removeAppFromFolderAndPlaceOnWorkspace(
            folderInfo = folderInfo,
            app = app1,
            targetWorkspacePosition = 0
        )

        assertTrue(success)
        // Folder had 1 item, now 0 items -> folder is removed completely, app1 is placed at pos 0
        assertEquals(2, adapter.itemCount)

        val item0 = adapter.getItem(0)
        assertTrue(item0 is LauncherItem.App)
        assertEquals(app1, (item0 as LauncherItem.App).appInfo)

        val item1 = adapter.getItem(1)
        assertTrue(item1 is LauncherItem.App)
        assertEquals(app2, (item1 as LauncherItem.App).appInfo)
    }
}
