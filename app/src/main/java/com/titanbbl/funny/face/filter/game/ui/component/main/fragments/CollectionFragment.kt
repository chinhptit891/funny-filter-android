package com.titanbbl.funny.face.filter.game.ui.component.main.fragments

import android.widget.Toast
import androidx.core.graphics.toColorInt
import com.titanbbl.funny.face.filter.game.R
import com.titanbbl.funny.face.filter.game.databinding.FragmentCollectionBinding
import com.titanbbl.funny.face.filter.game.ui.bases.BaseFragment
import com.titanbbl.funny.face.filter.game.ui.bases.ext.goneView
import com.titanbbl.funny.face.filter.game.ui.bases.ext.visibleView
import com.titanbbl.funny.face.filter.game.ui.bases.ext.slideInUp
import com.titanbbl.funny.face.filter.game.ui.bases.ext.slideOutDown
import com.titanbbl.funny.face.filter.game.ui.component.main.MainActivity
import com.titanbbl.funny.face.filter.game.ui.component.main.adapter.VideoCollectionAdapter
import com.titanbbl.funny.face.filter.game.model.VideoItem
import com.titanbbl.funny.face.filter.game.utils.Routes
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.ExecutorService
import kotlinx.coroutines.*

/**
 * Kho video local: liệt kê file trong filesDir/Videos, mở Result để xem lại,
 * hỗ trợ chế độ chọn nhiều để xóa.
 */
class CollectionFragment : BaseFragment<FragmentCollectionBinding>() {

    private lateinit var videoAdapter: VideoCollectionAdapter
    private val videoList = mutableListOf<VideoItem>()

    private val backgroundExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    private val backgroundScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private var isLoading = false

    private var isDeleteMode = false

    override fun getLayoutFragment(): Int {
        return R.layout.fragment_collection
    }

    override fun initViews() {
        super.initViews()
        setupRecyclerView()
        setupDeleteButton()
        loadVideosFromDirectory()
    }

    override fun onResume() {
        super.onResume()

        loadVideosFromDirectory()
    }

    fun onBackPressed(): Boolean {
        return if (isDeleteMode) {
            toggleDeleteMode()
            true
        } else {
            false
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()

        backgroundScope.cancel()
        backgroundExecutor.shutdown()
        videoAdapter.cleanup()
    }

    /** Gắn adapter lưới video; click item sẽ mở ResultActivity. */
    private fun setupRecyclerView() {
        videoAdapter = VideoCollectionAdapter(onItemClick = { videoItem ->

            playVideo(videoItem)
        }, onSelectionChanged = { selectedCount ->

            updateSelectedCount(selectedCount)
        })

        mBinding.rcvVideoCollection.apply {
            adapter = videoAdapter
        }
    }

    private fun setupDeleteButton() {
        mBinding.imvDelete.setOnClickListener {
            toggleDeleteMode()
        }

        mBinding.imvDelete.setOnLongClickListener {
            if (isDeleteMode) {
                videoAdapter.selectAll()
                true
            } else {
                false
            }
        }

        mBinding.tvCountVideoDelete.visibility = android.view.View.GONE

        mBinding.tvCountVideoDelete.setOnClickListener {
            if (isDeleteMode) {
                deleteSelectedVideos()
            }
        }
        mBinding.tvCountVideoDelete.setBackgroundResource(R.drawable.bg_count_video_delete_inactive)
        mBinding.tvCountVideoDelete.setTextColor("#D7D4D4".toColorInt())
    }

    /** Bật/tắt chế độ chọn để xóa; long-press nút xóa để chọn tất cả. */
    private fun toggleDeleteMode() {
        isDeleteMode = !isDeleteMode

        if (isDeleteMode) {

            mBinding.imvDelete.setImageResource(R.drawable.ic_close_collection)

            mBinding.tvCountVideoDelete.slideInUp()
            videoAdapter.setSelectionMode(true)
            updateSelectedCount(0)

        } else {

            mBinding.imvDelete.setImageResource(R.drawable.ic_delete_24)

            mBinding.tvCountVideoDelete.slideOutDown()
            videoAdapter.setSelectionMode(false)

            videoAdapter.deselectAll()

        }
    }

    private fun updateSelectedCount(count: Int) {
        mBinding.tvCountVideoDelete.text = "Selected $count"

        when (count) {
            0 -> {
                mBinding.tvCountVideoDelete.setBackgroundResource(R.drawable.bg_count_video_delete_inactive)
                mBinding.tvCountVideoDelete.setTextColor("#D7D4D4".toColorInt())
            }

            else -> {
                mBinding.tvCountVideoDelete.setBackgroundResource(R.drawable.bg_count_video_delete_active)
                mBinding.tvCountVideoDelete.setTextColor("#FFFFFF".toColorInt())
            }
        }
    }

    private fun deleteSelectedVideos() {
        val selectedItems = videoAdapter.getSelectedItems()
        if (selectedItems.isEmpty()) {
            Toast.makeText(context, getString(R.string.no_videos_selected), Toast.LENGTH_SHORT).show()
            return
        }

        com.titanbbl.funny.face.filter.game.ui.component.dialog.DialogConfirmDelete.show(
            requireContext(),
            title = "Delete Videos",
            message = getString(R.string.delete_file, selectedItems.size),
            onConfirm = { performDelete(selectedItems) },
            onCancel = {  }
        )
    }

    /** Xóa file video đã chọn trên background thread rồi reload danh sách. */
    private fun performDelete(selectedItems: List<VideoItem>) {
        backgroundScope.launch {
            try {
                var deletedCount = 0

                selectedItems.forEach { videoItem ->
                    val file = File(videoItem.filePath)
                    if (file.exists() && file.delete()) {
                        deletedCount++
                    }
                }

                withContext(Dispatchers.Main) {
                    if (deletedCount > 0) {
                        Toast.makeText(
                            context, "$deletedCount video(s) deleted", Toast.LENGTH_SHORT
                        ).show()

                        toggleDeleteMode()
                        loadVideosFromDirectory()
                    } else {
                        Toast.makeText(context, "Failed to delete videos", Toast.LENGTH_SHORT)
                            .show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Error deleting videos", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    /** Đọc thư mục Videos trên IO, tránh block UI. */
    private fun loadVideosFromDirectory() {

        if (isLoading) return

        isLoading = true
        showLoadingState()

        backgroundScope.launch {
            try {
                val videos = loadVideosInBackground()

                withContext(Dispatchers.Main) {
                    updateUIWithVideos(videos)
                    isLoading = false
                }
            } catch (e: Exception) {
                e.printStackTrace()

                withContext(Dispatchers.Main) {
                    showErrorState()
                    isLoading = false
                }
            }
        }
    }

    /** Quét file mp4/mov/avi, map sang VideoItem và sắp xếp mới nhất trước. */
    private suspend fun loadVideosInBackground(): List<VideoItem> {
        return withContext(Dispatchers.IO) {
            val videos = mutableListOf<VideoItem>()

            try {
                val videoDir = File(context?.filesDir, "Videos")
                if (videoDir.exists() && videoDir.isDirectory) {
                    val videoFiles = videoDir.listFiles { file ->
                        file.isFile && (file.extension.equals(
                            "mp4", ignoreCase = true
                        ) || file.extension.equals(
                            "mov", ignoreCase = true
                        ) || file.extension.equals("avi", ignoreCase = true))
                    }

                    videoFiles?.forEach { file ->
                        val videoItem = VideoItem(
                            id = file.absolutePath.hashCode().toLong(),
                            filePath = file.absolutePath,
                            fileName = file.name,
                            fileSize = file.length(),
                            dateCreated = file.lastModified(),
                            duration = 0L
                        )
                        videos.add(videoItem)
                    }

                    videos.sortByDescending { it.dateCreated }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            videos
        }
    }

    private fun updateUIWithVideos(videos: List<VideoItem>) {
        videoList.clear()
        videoList.addAll(videos)

        videoAdapter.submitList(videoList.toList())

        if (videoList.isEmpty()) {
            showEmptyState()
        } else {
            hideEmptyState()
        }
    }

    private fun showLoadingState() {

        hideEmptyState()
    }

    private fun showErrorState() {

        Toast.makeText(context, "Error loading videos", Toast.LENGTH_SHORT).show()
        showEmptyState()
    }

    private fun showEmptyState() {
        mBinding.imvDelete.goneView()
        mBinding.llNoCollection.visibleView()
    }

    private fun hideEmptyState() {
        mBinding.imvDelete.visibleView()
        mBinding.llNoCollection.visibility = android.view.View.GONE
    }

    /** Mở màn kết quả để phát lại video đã lưu. */
    private fun playVideo(videoItem: VideoItem) {
        try {
            activity?.let { Routes.startResultActivity(it, videoItem.filePath) }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Cannot play video", Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        fun newInstance() = CollectionFragment()
    }
}
