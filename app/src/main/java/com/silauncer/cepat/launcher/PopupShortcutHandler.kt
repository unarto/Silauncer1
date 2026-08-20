package com.silauncer.cepat.launcher

import android.app.ActivityOptions
import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Rect
import android.os.Build
import android.view.View
import androidx.appcompat.app.AlertDialog
import com.silauncer.cepat.R
import com.silauncer.cepat.apps.AppActionHandler
import com.silauncer.cepat.apps.AppInfo
import com.silauncer.cepat.apps.PackageManagerHelper

class PopupShortcutHandler(private val context: Context, private val actionHandler: AppActionHandler) {
    private var activeDialog: AlertDialog? = null

    fun showAppMenu(app: AppInfo, view: View) {
        dismissAppMenu()

        val shortcuts = fetchShortcuts(app)
        val options = mutableListOf<String>()
        val actions = mutableListOf<() -> Unit>()

        // Dynamic shortcuts
        for (shortcut in shortcuts) {
            options.add(shortcut.shortLabel?.toString() ?: shortcut.id)
            actions.add { launchShortcut(app, shortcut, view) }
        }

        // System shortcuts
        options.add(context.getString(R.string.app_info))
        actions.add {
            val bounds = Rect()
            view.getGlobalVisibleRect(bounds)
            val opts = ActivityOptions.makeBasic().toBundle()
            PackageManagerHelper(context).startDetailsActivityForInfo(app, bounds, opts)
        }

        options.add(context.getString(R.string.uninstall))
        actions.add { actionHandler.requestUninstall(app) }

        activeDialog = AlertDialog.Builder(context)
            .setTitle(app.name)
            .setItems(options.toTypedArray()) { _, which ->
                actions[which]()
            }
            .setOnDismissListener { activeDialog = null }
            .show()
    }

    private fun fetchShortcuts(app: AppInfo): List<ShortcutInfo> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            if (launcherApps.hasShortcutHostPermission()) {
                val query = LauncherApps.ShortcutQuery()
                query.setPackage(app.packageName)
                query.setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED or LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST)
                try {
                    val shortcuts = launcherApps.getShortcuts(query, app.user)
                    return shortcuts ?: emptyList()
                } catch (e: SecurityException) {
                    // Ignore
                } catch (e: IllegalStateException) {
                    // Ignore
                }
            }
        }
        return emptyList()
    }

    private fun launchShortcut(app: AppInfo, shortcut: ShortcutInfo, view: View) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            val bounds = Rect()
            view.getGlobalVisibleRect(bounds)
            try {
                launcherApps.startShortcut(app.packageName, shortcut.id, bounds, null, app.user)
            } catch (e: android.content.ActivityNotFoundException) {
                // Ignore
            } catch (e: SecurityException) {
                // Ignore
            } catch (e: IllegalStateException) {
                // Ignore
            }
        }
    }

    fun dismissAppMenu() {
        activeDialog?.dismiss()
        activeDialog = null
    }
}
