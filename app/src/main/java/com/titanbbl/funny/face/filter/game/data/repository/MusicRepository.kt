package com.titanbbl.funny.face.filter.game.data.repository

import com.titanbbl.funny.face.filter.game.data.api.MusicApiService
import com.titanbbl.funny.face.filter.game.model.api.Song

/**
 * Repository nhạc nền: gọi [MusicApiService] và trả danh sách [Song] cho UI.
 */
class MusicRepository(
    private val apiService: MusicApiService
) {
    /** Lấy danh sách bài hát từ soundFilter.json. */
    suspend fun getMusic(): MutableList<Song> {
        return apiService.getMusic().songs.toMutableList()
    }

    companion object {
        private const val TAG = "PredictionRepository"
        private var instance: MusicRepository? = null

        fun getInstance(): MusicRepository {
            return instance ?: synchronized(this) {
                instance ?: MusicRepository(MusicApiService.create()).also { instance = it }
            }
        }
    }
}
