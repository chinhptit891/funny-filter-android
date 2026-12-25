package com.titanbbl.funny.face.filter.game.ui.component.main.utils

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import kotlinx.coroutines.*
import java.io.File
import android.media.MediaMetadataRetriever
import java.util.concurrent.ConcurrentHashMap

/**
 * Cache thumbnail video local cho Collection.
 * Tránh decode lại MediaMetadataRetriever mỗi lần bind item.
 */
class BitmapCache private constructor() {

    companion object {
        @Volatile
        private var INSTANCE: BitmapCache? = null

        fun getInstance(): BitmapCache {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: BitmapCache().also { INSTANCE = it }
            }
        }
    }

    private val bitmapCache: LruCache<String, Bitmap> = LruCache(50)

    private val pendingRequests = ConcurrentHashMap<String, Deferred<Bitmap?>>()

    private val backgroundScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    suspend fun getBitmap(context: Context, videoPath: String, isLastFrame: Boolean = true): Bitmap? {
        val cacheKey = "${videoPath}_${if (isLastFrame) "last" else "first"}"

        bitmapCache.get(cacheKey)?.let { return it }

        pendingRequests[cacheKey]?.let { deferred ->
            return deferred.await()
        }

        val deferred = backgroundScope.async {
            try {
                val bitmap = if (isLastFrame) {
                    extractLastFrameBitmap(videoPath)
                } else {
                    extractFirstFrameBitmap(videoPath)
                }

                bitmap?.let { bitmapCache.put(cacheKey, it) }

                bitmap
            } catch (e: Exception) {
                e.printStackTrace()
                null
            } finally {

                pendingRequests.remove(cacheKey)
            }
        }

        pendingRequests[cacheKey] = deferred
        return deferred.await()
    }

    private fun extractLastFrameBitmap(videoPath: String): Bitmap? {
        return try {
            val file = File(videoPath)
            if (!file.exists()) return null

            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(videoPath)

            val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val durationMs = durationStr?.toLongOrNull() ?: 0L

            val lastFrameTime = if (durationMs > 100) durationMs - 100 else 0L

            val bitmap = retriever.getFrameAtTime(lastFrameTime * 1000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)

            retriever.release()
            bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun extractFirstFrameBitmap(videoPath: String): Bitmap? {
        return try {
            val file = File(videoPath)
            if (!file.exists()) return null

            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(videoPath)

            val bitmap = retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)

            retriever.release()
            bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun clearCache() {
        bitmapCache.evictAll()
        pendingRequests.clear()
    }

    fun removeFromCache(videoPath: String) {
        val lastFrameKey = "${videoPath}_last"
        val firstFrameKey = "${videoPath}_first"
        bitmapCache.remove(lastFrameKey)
        bitmapCache.remove(firstFrameKey)
    }

    fun cleanup() {
        backgroundScope.cancel()
        clearCache()
    }
}
