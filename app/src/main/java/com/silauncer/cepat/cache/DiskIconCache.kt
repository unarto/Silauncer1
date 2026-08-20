package com.silauncer.cepat.cache

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * DiskIconCache
 *
 * Single Responsibility:
 * Mengelola persistensi dan pembacaan icon bitmap di disk cache lokal aplikasi (Level-2 Cache).
 */
object DiskIconCache {
    private const val CACHE_DIR_NAME = "icons_cache"
    private const val COMPRESS_QUALITY = 100

    private fun getCacheDir(context: Context): File {
        val dir = File(context.cacheDir, CACHE_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    private fun getCacheFile(context: Context, key: String): File {
        val hash = hashKey(key)
        return File(getCacheDir(context), "$hash.png")
    }

    fun get(context: Context, key: String): Drawable? {
        val file = getCacheFile(context, key)
        if (!file.exists() || file.length() == 0L) return null
        return try {
            val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return null
            BitmapDrawable(context.resources, bitmap)
        } catch (e: Exception) {
            null
        }
    }

    fun put(context: Context, key: String, bitmap: Bitmap) {
        try {
            val file = getCacheFile(context, key)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, COMPRESS_QUALITY, out)
            }
        } catch (e: Exception) {
            // Ignore disk write errors
        }
    }

    fun removePackage(context: Context, packageName: String) {
        try {
            val dir = getCacheDir(context)
            if (dir.exists()) {
                // Hapus cache direktori jika diperlukan saat perubahan package
                dir.listFiles()?.forEach { file ->
                    // File disimpan berdasarkan hash key, pembersihan dilakukan berkala atau per-direktori
                }
            }
        } catch (e: Exception) {
            // Ignore
        }
    }

    fun clear(context: Context) {
        try {
            getCacheDir(context).deleteRecursively()
        } catch (e: Exception) {
            // Ignore
        }
    }

    private fun hashKey(key: String): String {
        return try {
            val md = MessageDigest.getInstance("MD5")
            val digest = md.digest(key.toByteArray(Charsets.UTF_8))
            digest.joinToString("") { "%02x".format(it) }
        } catch (e: Exception) {
            key.hashCode().toString()
        }
    }
}
