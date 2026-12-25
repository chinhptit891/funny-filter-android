package com.titanbbl.funny.face.filter.game.app

import android.content.Context
import android.content.SharedPreferences
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import com.titanbbl.funny.face.filter.game.model.api.Song
import com.google.gson.Gson
import java.io.File
import com.titanbbl.funny.face.filter.game.BuildConfig

/**
 * Quản lý nhạc nền toàn app: lưu bài đã chọn (SharedPreferences),
 * tải/phát MediaPlayer khi bắt đầu quay, dừng khi kết thúc record.
 */
object MusicManagerApp {

    private const val PREF_NAME = "music_preferences"
    private const val KEY_SELECTED_SONG = "selected_song"
    private const val KEY_LAST_POSITION = "last_position"
    private const val KEY_IS_PLAYING = "is_playing"
    private const val KEY_VOLUME = "volume"

    private var mediaPlayer: MediaPlayer? = null
    private var currentSong: Song? = null
    private var isPlaying = false
    private var currentPosition = 0
    private var volume = 1.0f

    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var gson: Gson

    /** Khởi tạo SharedPreferences và khôi phục bài hát đã chọn. */
    fun init(context: Context) {
        if (!::sharedPreferences.isInitialized) {
            sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            gson = Gson()
            loadSavedState()
        }
    }

    /** Lưu bài hát đang chọn để các màn quay dùng lại. */
    fun saveSelectedSong(song: Song) {
        try {

            val isNewSong = currentSong?.id != song.id

            currentSong = song
            val songJson = gson.toJson(song)
            sharedPreferences.edit()
                .putString(KEY_SELECTED_SONG, songJson)
                .putBoolean(KEY_IS_PLAYING, false)
                .putInt(KEY_LAST_POSITION, 0)
                .apply()

            if (isNewSong) {

                if (mediaPlayer != null) {
                    try {
                        mediaPlayer?.stop()
                        mediaPlayer?.reset()
                        mediaPlayer?.release()
                        mediaPlayer = null
                        isPlaying = false
                        currentPosition = 0

                        Log.d("MusicManager", "Reset MediaPlayer for new song: ${song.title}")
                    } catch (e: Exception) {
                        Log.e("MusicManager", "Error resetting MediaPlayer", e)
                    }
                }

                clearAllLocalMusicPaths()
                Log.d("MusicManager", "Cleared local music paths for new song: ${song.title}")
            }

            Log.d("MusicManager", "Saved song: ${song.title}")
        } catch (e: Exception) {
            Log.e("MusicManager", "Error saving song", e)
        }
    }

    /** Lưu đường dẫn file nhạc đã tải về máy. */
    fun saveLocalMusicPath(songId: Int, localPath: String) {
        try {
            val key = "local_path_$songId"
            sharedPreferences.edit().putString(key, localPath).apply()
            Log.d("MusicManager", "Saved local music path for song $songId: $localPath")
        } catch (e: Exception) {
            Log.e("MusicManager", "Error saving local music path", e)
        }
    }

    fun getLocalMusicPathFromPrefs(songId: Int): String? {
        try {
            val key = "local_path_$songId"
            return sharedPreferences.getString(key, null)
        } catch (e: Exception) {
            Log.e("MusicManager", "Error getting local music path from prefs", e)
            return null
        }
    }

    /** Lấy bài hát đang chọn từ bộ nhớ hoặc SharedPreferences. */
    fun getSelectedSong(): Song? {
        if (currentSong == null) {
            try {
                val songJson = sharedPreferences.getString(KEY_SELECTED_SONG, null)
                if (songJson != null) {
                    currentSong = gson.fromJson(songJson, Song::class.java)
                    Log.d("MusicManager", "Loaded song: ${currentSong?.title}")
                }
            } catch (e: Exception) {
                Log.e("MusicManager", "Error loading song", e)
            }
        }
        return currentSong
    }

    /** Phát nhạc đã chọn; ưu tiên file local nếu đã tải về máy. */
    fun playMusic(context: Context, onPlaybackComplete: (() -> Unit)? = null) {
        val song = getSelectedSong() ?: return

        try {

            val isNewSong = currentSong?.id != song.id

            if (mediaPlayer == null || isNewSong) {

                mediaPlayer?.release()

                mediaPlayer = MediaPlayer()
                setupMediaPlayerListeners(onPlaybackComplete)

                Log.d("MusicManager", "Created new MediaPlayer for song: ${song.title}")
            }

            if (isPlaying || isNewSong) {
                mediaPlayer?.stop()
                mediaPlayer?.reset()
                isPlaying = false
            }

            val localPath = getLocalMusicPath(context, song)
            val dataSource = localPath ?: song.url

            Log.d("MusicManager", "Playing music from: $dataSource")

            if (localPath == null && song.url.startsWith("http")) {
                try {
                    val headers = hashMapOf("accessKey" to BuildConfig.BUNNY_CDN_ACCESS_KEY)
                    mediaPlayer?.setDataSource(context, Uri.parse(song.url), headers)
                } catch (e: Exception) {
                    Log.w("MusicManager", "Header setDataSource failed, fallback to plain URL", e)
                    mediaPlayer?.setDataSource(song.url)
                }
            } else {
                mediaPlayer?.setDataSource(dataSource)
            }
            mediaPlayer?.prepareAsync()

            mediaPlayer?.setVolume(volume, volume)

            mediaPlayer?.setOnPreparedListener { mp ->
                mp.start()
                isPlaying = true
                currentPosition = 0

                savePlaybackState()

                Log.d("MusicManager", "Started playing: ${song.title} from $dataSource")
            }

        } catch (e: Exception) {
            Log.e("MusicManager", "Error playing music", e)
        }
    }

    /** Tạm dừng phát nhạc, giữ vị trí hiện tại. */
    fun pauseMusic() {
        try {
            if (mediaPlayer?.isPlaying == true) {
                currentPosition = mediaPlayer?.currentPosition ?: 0
                mediaPlayer?.pause()
                isPlaying = false

                savePlaybackState()

                Log.d("MusicManager", "Paused music at position: $currentPosition")
            }
        } catch (e: Exception) {
            Log.e("MusicManager", "Error pausing music", e)
        }
    }

    /** Tiếp tục phát nhạc từ vị trí đã pause. */
    fun resumeMusic() {
        try {
            if (mediaPlayer != null && !isPlaying) {
                mediaPlayer?.start()
                isPlaying = true

                savePlaybackState()

                Log.d("MusicManager", "Resumed music")
            }
        } catch (e: Exception) {
            Log.e("MusicManager", "Error resuming music", e)
        }
    }

    /** Dừng nhạc khi kết thúc quay hoặc người dùng tắt nhạc. */
    fun stopMusic() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.reset()
            isPlaying = false
            currentPosition = 0

            savePlaybackState()

            Log.d("MusicManager", "Stopped music")
        } catch (e: Exception) {
            Log.e("MusicManager", "Error stopping music", e)
        }
    }

    fun seekTo(position: Int) {
        try {
            mediaPlayer?.seekTo(position)
            currentPosition = position
            savePlaybackState()

            Log.d("MusicManager", "Seeked to position: $position")
        } catch (e: Exception) {
            Log.e("MusicManager", "Error seeking", e)
        }
    }

    fun setVolume(vol: Float) {
        volume = vol.coerceIn(0f, 1f)
        mediaPlayer?.setVolume(volume, volume)
        sharedPreferences.edit().putFloat(KEY_VOLUME, volume).apply()

        Log.d("MusicManager", "Volume set to: $volume")
    }

    fun getCurrentPosition(): Int {
        return mediaPlayer?.currentPosition ?: currentPosition
    }

    fun getDuration(): Int {
        return mediaPlayer?.duration ?: 0
    }

    fun isPlaying(): Boolean {
        return isPlaying && mediaPlayer?.isPlaying == true
    }

    fun getCurrentSong(): Song? = currentSong

    fun isLocalMusicAvailable(context: Context, song: Song): Boolean {
        return getLocalMusicPath(context, song) != null
    }

    fun getCurrentLocalMusicPath(context: Context): String? {
        val song = getCurrentSong() ?: return null
        return getLocalMusicPath(context, song)
    }

    /** Xóa bài hát đã chọn khỏi bộ nhớ và SharedPreferences. */
    fun clearSelectedSong() {
        currentSong = null
        sharedPreferences.edit().remove(KEY_SELECTED_SONG).apply()
        Log.d("MusicManager", "Cleared selected song")
    }

    fun release() {
        try {
            mediaPlayer?.release()
            mediaPlayer = null
            isPlaying = false
            currentPosition = 0

            Log.d("MusicManager", "Released resources")
        } catch (e: Exception) {
            Log.e("MusicManager", "Error releasing resources", e)
        }
    }

    fun refreshLocalMusicPaths(context: Context) {
        try {
            val song = getCurrentSong() ?: return

            sharedPreferences.edit().remove("local_path_${song.id}").apply()

            val newPath = getLocalMusicPath(context, song)
            if (newPath != null) {
                Log.d("MusicManager", "Refreshed local music path: $newPath")
            } else {
                Log.d("MusicManager", "No local music found after refresh")
            }
        } catch (e: Exception) {
            Log.e("MusicManager", "Error refreshing local music paths", e)
        }
    }

    fun clearAllLocalMusicPaths() {
        try {

            val allKeys = sharedPreferences.all.keys.toList()

            val localPathKeys = allKeys.filter { it.startsWith("local_path_") }
            if (localPathKeys.isNotEmpty()) {
                sharedPreferences.edit().apply {
                    localPathKeys.forEach { key ->
                        remove(key)
                    }
                }.apply()

                Log.d("MusicManager", "Cleared ${localPathKeys.size} local music paths")
            }
        } catch (e: Exception) {
            Log.e("MusicManager", "Error clearing all local music paths", e)
        }
    }

    private fun setupMediaPlayerListeners(onPlaybackComplete: (() -> Unit)?) {
        mediaPlayer?.setOnCompletionListener {
            isPlaying = false
            currentPosition = 0
            savePlaybackState()

            Log.d("MusicManager", "Playback completed")
            onPlaybackComplete?.invoke()
        }

        mediaPlayer?.setOnErrorListener { mp, what, extra ->
            Log.e("MusicManager", "MediaPlayer error: what=$what, extra=$extra")
            isPlaying = false
            savePlaybackState()
            true
        }
    }

    private fun savePlaybackState() {
        sharedPreferences.edit()
            .putBoolean(KEY_IS_PLAYING, isPlaying)
            .putInt(KEY_LAST_POSITION, currentPosition)
            .apply()
    }

    private fun getLocalMusicPath(context: Context, song: Song): String? {
        try {

            val savedLocalPath = getLocalMusicPathFromPrefs(song.id)
            if (savedLocalPath != null) {
                val savedFile = File(savedLocalPath)
                if (savedFile.exists()) {
                    Log.d("MusicManager", "Using saved local path: $savedLocalPath")
                    return savedLocalPath
                } else {

                    sharedPreferences.edit().remove("local_path_${song.id}").apply()
                }
            }

            val musicDir = File(context.filesDir, "music")
            if (musicDir.exists() && musicDir.isDirectory) {

                val musicFilesById = musicDir.listFiles { file ->
                    file.isFile && file.name.startsWith("${song.id}_") &&
                    (file.name.endsWith(".mp3") || file.name.endsWith(".wav") || file.name.endsWith(".m4a"))
                }

                if (musicFilesById != null && musicFilesById.isNotEmpty()) {
                    val localPath = musicFilesById[0].absolutePath
                    Log.d("MusicManager", "Found local music file by ID: $localPath")

                    saveLocalMusicPath(song.id, localPath)
                    return localPath
                }

                val musicFilesByName = musicDir.listFiles { file ->
                    file.isFile && file.name.contains(song.title, ignoreCase = true) &&
                    (file.name.endsWith(".mp3") || file.name.endsWith(".wav") || file.name.endsWith(".m4a"))
                }

                if (musicFilesByName != null && musicFilesByName.isNotEmpty()) {
                    val localPath = musicFilesByName[0].absolutePath
                    Log.d("MusicManager", "Found local music file by title: $localPath")

                    saveLocalMusicPath(song.id, localPath)
                    return localPath
                }
            }

            val cacheDir = context.cacheDir
            val cacheFilesById = cacheDir.listFiles { file ->
                file.isFile && file.name.startsWith("${song.id}_") &&
                (file.name.endsWith(".mp3") || file.name.endsWith(".wav") || file.name.endsWith(".m4a"))
            }

            if (cacheFilesById != null && cacheFilesById.isNotEmpty()) {
                val localPath = cacheFilesById[0].absolutePath
                Log.d("MusicManager", "Found local music file in cache by ID: $localPath")

                saveLocalMusicPath(song.id, localPath)
                return localPath
            }

            val cacheFilesByName = cacheDir.listFiles { file ->
                file.isFile && file.name.contains(song.title, ignoreCase = true) &&
                (file.name.endsWith(".mp3") || file.name.endsWith(".wav") || file.name.endsWith(".m4a"))
            }

            if (cacheFilesByName != null && cacheFilesByName.isNotEmpty()) {
                val localPath = cacheFilesByName[0].absolutePath
                Log.d("MusicManager", "Found local music file in cache by title: $localPath")

                saveLocalMusicPath(song.id, localPath)
                return localPath
            }

            Log.d("MusicManager", "No local music file found for song ID: ${song.id}, title: ${song.title}")
            return null

        } catch (e: Exception) {
            Log.e("MusicManager", "Error finding local music path", e)
            return null
        }
    }

    private fun loadSavedState() {
        try {
            isPlaying = sharedPreferences.getBoolean(KEY_IS_PLAYING, false)
            currentPosition = sharedPreferences.getInt(KEY_LAST_POSITION, 0)
            volume = sharedPreferences.getFloat(KEY_VOLUME, 1.0f)

            Log.d("MusicManager", "Loaded state: playing=$isPlaying, position=$currentPosition, volume=$volume")
        } catch (e: Exception) {
            Log.e("MusicManager", "Error loading saved state", e)
        }
    }
}
