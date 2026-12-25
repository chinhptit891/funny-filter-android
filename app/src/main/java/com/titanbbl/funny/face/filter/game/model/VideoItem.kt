package com.titanbbl.funny.face.filter.game.model

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import com.titanbbl.funny.face.filter.game.ui.component.main.utils.BitmapCache
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Model video người dùng đã quay, lưu local trong filesDir/Videos.
 * Dùng cho Collection (xem lại, xóa) và Result (phát lại, chia sẻ).
 */
data class VideoItem(
    val id: Long,
    val filePath: String,
    val fileName: String,
    val fileSize: Long,
    val dateCreated: Long,
    val duration: Long,
    var isSelected: Boolean = false
) {
    /** Định dạng dung lượng file sang B / KB / MB / GB. */
    fun getFormattedFileSize(): String {
        return when {
            fileSize < 1024 -> "$fileSize B"
            fileSize < 1024 * 1024 -> "${fileSize / 1024} KB"
            fileSize < 1024 * 1024 * 1024 -> "${fileSize / (1024 * 1024)} MB"
            else -> "${fileSize / (1024 * 1024 * 1024)} GB"
        }
    }

    /** Định dạng ngày tạo file theo dd/MM/yyyy HH:mm. */
    fun getFormattedDate(): String {
        val date = Date(dateCreated)
        val format = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        return format.format(date)
    }

    fun getFormattedDuration(): String {
        if (duration <= 0) return "Unknown"

        val seconds = duration / 1000
        val minutes = seconds / 60
        val remainingSeconds = seconds % 60

        return if (minutes > 0) {
            String.format("%d:%02d", minutes, remainingSeconds)
        } else {
            String.format("%ds", remainingSeconds)
        }
    }

    suspend fun getLastFrameBitmap(context: Context): Bitmap? {
        return BitmapCache.Companion.getInstance().getBitmap(context, filePath, true)
    }

    suspend fun getFirstFrameBitmap(context: Context): Bitmap? {
        return BitmapCache.Companion.getInstance().getBitmap(context, filePath, false)
    }

    fun getFrameAtTime(timeMs: Long): Bitmap? {
        return try {
            val file = File(filePath)
            if (!file.exists()) return null

            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(filePath)

            val bitmap = retriever.getFrameAtTime(timeMs * 1000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)

            retriever.release()
            bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
