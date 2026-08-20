package com.silauncer.cepat.apps

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import com.silauncer.cepat.R

class AppActionHandler(private val context: Context) {
    fun launchApp(app: AppInfo) {
        val intent = app.launchIntent()
        startActivitySafely(intent, app.name)
    }

    fun requestUninstall(app: AppInfo) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:${app.packageName}")
        }
        startActivitySafely(intent, app.name)
    }

    private fun startActivitySafely(intent: Intent, appName: String) {
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "App not found: $appName", Toast.LENGTH_SHORT).show()
        } catch (e: SecurityException) {
            Toast.makeText(context, "Cannot open: $appName", Toast.LENGTH_SHORT).show()
        }
    }
}

