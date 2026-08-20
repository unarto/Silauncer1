package com.silauncer.cepat.touch

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.Toast
import com.silauncer.cepat.apps.AppActionHandler
import com.silauncer.cepat.apps.AppInfo

/**
 * Handles application shortcut launching, handling disabled states, and opening market links.
 */
object AppShortcutLaunchHandler {

    /**
     * Attempts to launch an app via [AppActionHandler] or direct Intent.
     */
    @JvmStatic
    fun launchApp(view: View?, appInfo: AppInfo, actionHandler: AppActionHandler? = null) {
        val context = view?.context ?: return
        try {
            if (actionHandler != null) {
                actionHandler.launchApp(appInfo)
            } else {
                val intent = appInfo.launchIntent()
                context.startActivity(intent)
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Cannot launch app: ${appInfo.name}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Handles clicking on a disabled shortcut or promise app item.
     */
    @JvmStatic
    fun handleDisabledItem(context: Context, packageName: String, disabledReason: String? = null): Boolean {
        val message = disabledReason ?: "App is currently unavailable"
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        return true
    }

    /**
     * Redirects user to Google Play Store page for given package name.
     */
    @JvmStatic
    fun launchMarketIntent(context: Context, packageName: String) {
        try {
            val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(marketIntent)
        } catch (e: Exception) {
            try {
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(webIntent)
            } catch (ex: Exception) {
                Toast.makeText(context, "Could not open store for $packageName", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
