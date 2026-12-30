package com.watchreview.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

object DiagramCache {
    private val thumbCache = ConcurrentHashMap<String, Bitmap>()
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "DiagramDecoder-8ac2").apply { priority = Thread.MIN_PRIORITY }
    }
    private val mainHandler = Handler(Looper.getMainLooper())

    private const val THUMB_MAX_WIDTH = 441

    fun getThumbnail(assetPath: String): Bitmap? = thumbCache[assetPath]

    fun prewarm(context: Context, assetPaths: Collection<String>) {
        val appCtx = context.applicationContext
        for (path in assetPaths) {
            if (!thumbCache.containsKey(path)) {
                decodeThumbnail(appCtx, path)?.let { thumbCache[path] = it }
            }
        }
    }

    fun loadThumbnailAsync(context: Context, assetPath: String, onReady: (Bitmap) -> Unit) {
        thumbCache[assetPath]?.let {
            onReady(it)
            return
        }
        val appCtx = context.applicationContext
        executor.execute {
            val bmp = thumbCache[assetPath] ?: decodeThumbnail(appCtx, assetPath)?.also {
                thumbCache[assetPath] = it
            }
            if (bmp != null) {
                mainHandler.post { onReady(bmp) }
            }
        }
    }

    fun loadFullResAsync(context: Context, assetPath: String, onReady: (Bitmap) -> Unit) {
        val appCtx = context.applicationContext
        executor.execute {
            val bmp = runCatching {
                appCtx.assets.open(assetPath).use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()
            if (bmp != null) {
                mainHandler.post { onReady(bmp) }
            }
        }
    }

    private fun decodeThumbnail(context: Context, assetPath: String): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, bounds) }

            var sample = 1
            while (bounds.outWidth / (sample * 2) >= THUMB_MAX_WIDTH) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, opts) }
        }.getOrNull()
    }
}
