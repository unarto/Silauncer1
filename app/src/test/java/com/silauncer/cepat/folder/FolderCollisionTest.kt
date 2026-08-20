package com.silauncer.cepat.folder

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import com.silauncer.cepat.apps.AppInfo
import com.silauncer.cepat.home.AppAdapter
import com.silauncer.cepat.launcher.FolderCollisionHelper
import com.silauncer.cepat.launcher.LauncherItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE, application = Application::class)
class FolderCollisionTest {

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
    fun testAppAdapterCreatesFolderFromTwoApps() {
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

        adapter.submitList(listOf(app1, app2, app3))
        assertEquals(3, adapter.itemCount)

        // Drop item at position 1 (app2) onto item at position 0 (app1)
        val folder = adapter.createFolderAt(targetPosition = 0, sourcePosition = 1, folderTitle = "Utilities")

        assertNotNull(folder)
        assertEquals("Utilities", folder?.title)
        assertEquals(2, folder?.itemCount())
        assertEquals(app1, folder?.getItem(0))
        assertEquals(app2, folder?.getItem(1))

        // Adapter should now have 2 items: 1 Folder and 1 App (app3)
        assertEquals(2, adapter.itemCount)
        val firstItem = adapter.getItem(0)
        assertTrue(firstItem is LauncherItem.Folder)
        assertEquals(folder, (firstItem as LauncherItem.Folder).folderInfo)

        val secondItem = adapter.getItem(1)
        assertTrue(secondItem is LauncherItem.App)
        assertEquals(app3, (secondItem as LauncherItem.App).appInfo)
    }

    @Test
    fun testAppAdapterAddsAppToExistingFolder() {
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

        val initialFolder = FolderInfo(initialTitle = "Work", initialContents = listOf(app1, app2))
        adapter.submitLauncherItems(listOf(LauncherItem.Folder(initialFolder), LauncherItem.App(app3)))
        assertEquals(2, adapter.itemCount)

        // Drop app3 (pos 1) into Folder (pos 0)
        val updatedFolder = adapter.createFolderAt(targetPosition = 0, sourcePosition = 1)

        assertNotNull(updatedFolder)
        assertEquals(3, updatedFolder?.itemCount())
        assertEquals(app3, updatedFolder?.getItem(2))
        assertEquals(1, adapter.itemCount)
    }

    @Test
    fun testCollisionHelperHoverStateManagement() {
        val collisionHelper = FolderCollisionHelper(context)
        val dummyView = View(context)

        // Hover enter
        val targetResult = FolderCollisionHelper.DropTargetResult(
            position = 1,
            viewHolder = object : RecyclerView.ViewHolder(dummyView) {},
            itemView = dummyView,
            distancePx = 15f
        )

        collisionHelper.updateHoverState(targetResult)
        collisionHelper.clearHover()
    }
}
