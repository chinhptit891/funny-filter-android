package com.titanbbl.funny.face.filter.game.ui.component.main.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.titanbbl.funny.face.filter.game.databinding.ItemCollectionBinding
import android.widget.Toast
import com.titanbbl.funny.face.filter.game.R
import com.titanbbl.funny.face.filter.game.ui.bases.ext.loadBitmapWithPlaceholder
import com.titanbbl.funny.face.filter.game.ui.bases.ext.setPlaceholder
import com.titanbbl.funny.face.filter.game.ui.bases.ext.setErrorImage
import com.titanbbl.funny.face.filter.game.model.VideoItem
import kotlinx.coroutines.*
import android.content.Context

/**
 * Adapter lưới Collection: hiển thị thumbnail VideoItem,
 * hỗ trợ selection mode để xóa nhiều video.
 */
class VideoCollectionAdapter(
    private val onItemClick: (VideoItem) -> Unit,
    private val onSelectionChanged: (Int) -> Unit = {}
) : ListAdapter<VideoItem, VideoCollectionAdapter.VideoViewHolder>(VideoDiffCallback()) {

    private val adapterScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private val loadingJobs = mutableMapOf<Long, Job>()

    private var isSelectionMode = false

    /** Bật/tắt chế độ chọn nhiều video để xóa. */
    fun setSelectionMode(enabled: Boolean) {
        isSelectionMode = enabled

        if (!enabled) {
            currentList.forEach { it.isSelected = false }
        }
        notifyDataSetChanged()
    }

    /** Trả về các video đang được chọn trong chế độ xóa. */
    fun getSelectedItems(): List<VideoItem> {
        return currentList.filter { it.isSelected }
    }

    fun getSelectedCount(): Int {
        return currentList.count { it.isSelected }
    }

    fun selectAll() {
        currentList.forEach { it.isSelected = true }
        notifyDataSetChanged()
        onSelectionChanged(getSelectedCount())
    }

    fun deselectAll() {
        currentList.forEach { it.isSelected = false }
        notifyDataSetChanged()
        onSelectionChanged(getSelectedCount())
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VideoViewHolder {
        val binding = ItemCollectionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return VideoViewHolder(binding)
    }

    override fun onBindViewHolder(holder: VideoViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class VideoViewHolder(
        private val binding: ItemCollectionBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        private var hasImageError: Boolean = false

        init {
            binding.root.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    val videoItem = getItem(position)

                    if (isSelectionMode) {

                        videoItem.isSelected = !videoItem.isSelected

                        binding.checkmark.visibility = if (videoItem.isSelected) android.view.View.VISIBLE else android.view.View.GONE
                        onSelectionChanged(getSelectedCount())
                    } else if (hasImageError) {

                        Toast.makeText(
                            binding.root.context,
                            binding.root.context.getString(R.string.video_error),
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {

                        onItemClick(videoItem)
                    }
                }
            }
        }

        fun bind(videoItem: VideoItem) {

            loadingJobs[videoItem.id]?.cancel()

            binding.imvCollection.setPlaceholder()
            hasImageError = false

            binding.checkDelete.visibility = if (isSelectionMode) android.view.View.VISIBLE else android.view.View.GONE
            binding.checkmark.visibility = if (videoItem.isSelected) android.view.View.VISIBLE else android.view.View.GONE

            binding.selectionOverlay.visibility = if (isSelectionMode && videoItem.isSelected) android.view.View.VISIBLE else android.view.View.GONE

            val job = adapterScope.launch {
                try {
                    val bitmap = withContext(Dispatchers.IO) {
                        videoItem.getLastFrameBitmap(binding.root.context)
                    }

                    if (bindingAdapterPosition != RecyclerView.NO_POSITION &&
                        getItem(bindingAdapterPosition).id == videoItem.id) {

                        if (bitmap != null) {
                            binding.imvCollection.loadBitmapWithPlaceholder(
                                binding.root.context,
                                bitmap
                            )
                        } else {
                            hasImageError = true
                            binding.imvCollection.setErrorImage()
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    if (bindingAdapterPosition != RecyclerView.NO_POSITION &&
                        getItem(bindingAdapterPosition).id == videoItem.id) {
                        hasImageError = true
                        binding.imvCollection.setErrorImage()
                    }
                }
            }

            loadingJobs[videoItem.id] = job
        }
    }

    private class VideoDiffCallback : DiffUtil.ItemCallback<VideoItem>() {
        override fun areItemsTheSame(oldItem: VideoItem, newItem: VideoItem): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: VideoItem, newItem: VideoItem): Boolean {
            return oldItem == newItem
        }
    }

    fun cleanup() {
        adapterScope.cancel()
        loadingJobs.values.forEach { it.cancel() }
        loadingJobs.clear()
    }
}
