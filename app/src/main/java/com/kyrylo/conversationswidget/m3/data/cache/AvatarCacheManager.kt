package com.kyrylo.conversationswidget.m3.data.cache

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlin.math.min

/**
 * Persists tiny downscaled WebP contact avatars (96x96) and app badge icons (48x48)
 * to keep RemoteViews IPC payloads tiny and snappy.
 */
class AvatarCacheManager(
    private val context: Context,
) {
    private val avatarsDir = File(context.filesDir, "avatars").apply { mkdirs() }
    private val appIconsDir = File(context.filesDir, "app_icons").apply { mkdirs() }

    fun saveAvatar(conversationKey: String, icon: Icon?): String? {
        if (icon == null) return null
        val drawable = runCatching { icon.loadDrawable(context) }.getOrNull() ?: return null
        val bitmap = drawableToCenterCroppedBitmap(drawable, AVATAR_SIZE_PX) ?: return null
        val outFile = File(avatarsDir, "${sha256Prefix(conversationKey)}.webp")
        return runCatching {
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, 82, fos)
            }
            bitmap.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    fun loadAvatarBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    fun getOrCacheAppIcon(packageName: String): Bitmap? {
        val outFile = File(appIconsDir, "${sha256Prefix(packageName)}.webp")
        if (outFile.exists()) {
            runCatching { BitmapFactory.decodeFile(outFile.absolutePath) }
                .getOrNull()
                ?.let { return it }
        }
        val drawable = runCatching {
            context.packageManager.getApplicationIcon(packageName)
        }.getOrNull() ?: return null

        val bitmap = drawableToCenterCroppedBitmap(drawable, APP_ICON_SIZE_PX) ?: return null
        runCatching {
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, 85, fos)
            }
        }
        return bitmap
    }

    fun pruneUnusedAvatars(activePaths: Set<String>) {
        val files = avatarsDir.listFiles() ?: return
        for (file in files) {
            if (file.absolutePath !in activePaths) {
                runCatching { file.delete() }
            }
        }
    }

    private fun drawableToCenterCroppedBitmap(drawable: Drawable, targetSizePx: Int): Bitmap? {
        val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: targetSizePx
        val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: targetSizePx

        // Render at a bounded resolution first, then center-crop into targetSizePx square
        val scale = targetSizePx.toFloat() / min(intrinsicW, intrinsicH).toFloat()
        val drawW = (intrinsicW * scale).toInt().coerceIn(targetSizePx, targetSizePx * 2)
        val drawH = (intrinsicH * scale).toInt().coerceIn(targetSizePx, targetSizePx * 2)

        return runCatching {
            val bitmap = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val left = (targetSizePx - drawW) / 2
            val top = (targetSizePx - drawH) / 2
            drawable.setBounds(left, top, left + drawW, top + drawH)
            drawable.draw(canvas)
            bitmap
        }.getOrNull()
    }

    private fun sha256Prefix(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val AVATAR_SIZE_PX = 96
        private const val APP_ICON_SIZE_PX = 48
    }
}
