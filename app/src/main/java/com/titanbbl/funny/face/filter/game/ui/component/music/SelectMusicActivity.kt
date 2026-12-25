package com.titanbbl.funny.face.filter.game.ui.component.music

import android.app.Activity
import android.os.Bundle
import androidx.activity.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.titanbbl.funny.face.filter.game.R
import com.titanbbl.funny.face.filter.game.databinding.ActivityMusicSelectBinding
import com.titanbbl.funny.face.filter.game.app.MusicManagerApp
import com.titanbbl.funny.face.filter.game.model.api.Song
import com.titanbbl.funny.face.filter.game.ui.bases.BaseActivity
import android.util.Log
import com.titanbbl.funny.face.filter.game.ui.component.dialog.DialogLoading

/**
 * Màn chọn nhạc nền khi quay video.
 * Tải danh sách từ MusicApiService, lưu bài đã chọn vào MusicManagerApp.
 */
class SelectMusicActivity : BaseActivity<ActivityMusicSelectBinding>() {

    private val viewModel: MusicViewModel by viewModels()
    private lateinit var musicAdapter: MusicAdapter
    private var selectedSong: Song? = null

    private val dialogLoading by lazy { DialogLoading(this) }

    override fun getLayoutActivity(): Int {
        return R.layout.activity_music_select
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setupViews()
        setupRecyclerView()
        setupClickListeners()
        observeViewModel()

        loadPreviouslySelectedSong()
    }

    private fun setupViews() {

    }

    /** Gắn danh sách nhạc và callback khi chọn một bài. */
    private fun setupRecyclerView() {
        musicAdapter = MusicAdapter(this, mutableListOf()) { song, position ->

            selectedSong = song

            Log.d("SelectMusicActivity", "Selected song: ${song.title}")
        }

        mBinding.rvMusic.apply {
            layoutManager = LinearLayoutManager(this@SelectMusicActivity)
            adapter = musicAdapter
        }

        musicAdapter.setRecyclerView(mBinding.rvMusic)
    }

    private fun setupClickListeners() {

        mBinding.btnBack.setOnClickListener {
            onBackPressed()
        }

        mBinding.btnDone.setOnClickListener {
            selectedSong?.let { song ->
                // Lưu bài hát để các Activity quay phát khi bắt đầu record.
                MusicManagerApp.saveSelectedSong(song)

                Log.d("SelectMusicActivity", "Done button clicked, saved song: ${song.title}")

                setResult(Activity.RESULT_OK)
            }
            finish()
        }
    }

    /** Quan sát danh sách nhạc, loading và khôi phục bài đã chọn trước đó. */
    private fun observeViewModel() {
        viewModel.musicList.observe(this) { songs ->
            musicAdapter.updateMusicList(songs)

            val previouslySelectedSong = MusicManagerApp.getSelectedSong()
            if (previouslySelectedSong != null) {
                val index = songs.indexOfFirst { it.id == previouslySelectedSong.id }
                if (index != -1) {
                    musicAdapter.setSelectedPosition(index)
                    selectedSong = previouslySelectedSong
                    Log.d("SelectMusicActivity", "Restored previously selected song: ${previouslySelectedSong.title}")
                }
            }
        }

        viewModel.isLoading.observe(this) { isLoading ->

            if (isLoading) {
                dialogLoading.show()
            } else {
                dialogLoading.dismiss()
            }
        }

        viewModel.error.observe(this) { error ->
            error?.let {

            }
        }
    }

    private fun loadPreviouslySelectedSong() {
        val savedSong = MusicManagerApp.getSelectedSong()
        if (savedSong != null) {
            selectedSong = savedSong
            Log.d("SelectMusicActivity", "Loaded previously selected song: ${savedSong.title}")
        }
    }

    fun hasSelectedSong(): Boolean {
        return selectedSong != null || MusicManagerApp.getSelectedSong() != null
    }

    fun getSelectedSong(): Song? {
        return selectedSong ?: MusicManagerApp.getSelectedSong()
    }

    fun clearSelectedSong() {
        selectedSong = null
        MusicManagerApp.clearSelectedSong()
        Log.d("SelectMusicActivity", "Cleared selected song")
    }

    override fun onDestroy() {
        super.onDestroy()

        if (::musicAdapter.isInitialized) {
            musicAdapter.releaseMediaPlayer()
        }

        if (dialogLoading.isShowing){
            dialogLoading.dismiss()
        }

    }

    override fun onBackPressed() {
        super.onBackPressed()

        if (::musicAdapter.isInitialized) {
            musicAdapter.releaseMediaPlayer()
        }
    }
}
