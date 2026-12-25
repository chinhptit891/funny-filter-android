package com.titanbbl.funny.face.filter.game.ui.component.main.adapter

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import androidx.databinding.ViewDataBinding
import androidx.viewpager2.widget.ViewPager2
import com.titanbbl.funny.face.filter.game.R
import com.titanbbl.funny.face.filter.game.databinding.ItemVideoFilterBinding
import com.titanbbl.funny.face.filter.game.model.VideoFilterItem
import com.titanbbl.funny.face.filter.game.ui.bases.BaseRecyclerView
import com.titanbbl.funny.face.filter.game.ui.component.main.MainActivity
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.MediaItem
import com.google.android.exoplayer2.Player
import com.google.android.exoplayer2.source.DefaultMediaSourceFactory
import com.google.android.exoplayer2.upstream.DefaultHttpDataSource

private const val TAG = "VideoFilterAdapter"

/**
 * Adapter ViewPager2 của Home: mỗi item là một video filter.
 * Phát preview bằng ExoPlayer, gắn header accessKey CDN, chỉ play khi tab Home đang active.
 */
class VideoFilterAdapter(
    private val onTryNowClick: (VideoFilterItem) -> Unit
) : BaseRecyclerView<VideoFilterItem>() {

    private var viewPager: ViewPager2? = null
    private val visibleItems = mutableSetOf<Int>()
    private val videoHolders = mutableMapOf<Int, VideoHolder>()
    private val handler = Handler(Looper.getMainLooper())

    private var isDataShuffled = false

    private var shuffledData: List<VideoFilterItem> = emptyList()

    override fun getItemLayout(): Int = R.layout.item_video_filter

    /** Nhận danh sách mới; lần đầu sẽ shuffle và giữ thứ tự đó cho các lần bind sau. */
    override fun submitData(newData: List<VideoFilterItem>) {
        Log.d(
            TAG,
            "submitData: newData.size=${newData.size}, currentPosition=$currentPosition, isDataShuffled=$isDataShuffled"
        )

        val previousPosition = currentPosition

        if (!isDataShuffled) {

            shuffledData = newData.shuffled()
            isDataShuffled = true
            Log.d(TAG, "First time: Data shuffled and stored")
        }

        list.clear()
        list.addAll(shuffledData)
        notifyDataSetChanged()

        if (previousPosition >= 0 && previousPosition < list.size) {
            currentPosition = previousPosition
            Log.d(TAG, "submitData: Maintained currentPosition=$currentPosition")
        } else if (list.isNotEmpty()) {
            currentPosition = 0
            Log.d(TAG, "submitData: Reset currentPosition to 0")
        }

        Log.d(TAG, "submitData: Final currentPosition=$currentPosition, list.size=${list.size}")
    }

    /** Xáo trộn lại danh sách khi người dùng bấm tab Direction/Suggestion. */
    fun shuffleData() {
        Log.d(TAG, "shuffData: Shuffling data")
        shuffledData = list.shuffled()
        isDataShuffled = true
        submitData(shuffledData)
    }

    /**
     * Bind tên filter, thống kê like/view/share và tạo ExoPlayer.
     * Video CDN yêu cầu header accessKey nên dùng DefaultHttpDataSource tùy biến.
     */
    override fun setData(binding: ViewDataBinding, item: VideoFilterItem, layoutPosition: Int) {
        if (binding is ItemVideoFilterBinding) {
            binding.apply {
                tvFilterName.text = item.filterName
                tvLikes.text = item.likes
                tvViews.text = item.views
                tvShares.text = item.shares

                val dataSourceFactory = DefaultHttpDataSource.Factory().setDefaultRequestProperties(
                    mapOf(
                        "accessKey" to item.accessKey
                    )
                )

                val player = ExoPlayer.Builder(root.context).setMediaSourceFactory(
                    DefaultMediaSourceFactory(dataSourceFactory)
                ).build().apply {
                    repeatMode = Player.REPEAT_MODE_ONE
                    playWhenReady = false

                    setMediaItem(MediaItem.fromUri(item.videoUrl))
                    prepare()
                }

                player.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {

                        if (playbackState == Player.STATE_READY && !isHomeTabActive()) {
                            player.playWhenReady = false
                        }
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {

                        if (isPlaying && !isHomeTabActive()) {
                            player.playWhenReady = false
                        }
                    }
                })

                playerView.player = player

                btnPlayPause.setImageResource(R.drawable.ic_play_home)
                btnPlayPause.visibility = View.GONE

                videoHolders[layoutPosition] = VideoHolder(binding, player)
            }
        }
    }

    override fun onClickViews(binding: ViewDataBinding, obj: VideoFilterItem, layoutPosition: Int) {
        super.onClickViews(binding, obj, layoutPosition)
        if (binding is ItemVideoFilterBinding) {
            binding.btnTryNow.setOnClickListener {
                onTryNowClick(obj)
            }

            binding.playerView.setOnClickListener {
                videoHolders[layoutPosition]?.togglePlayPause()
                videoHolders[layoutPosition]?.showControls()
            }

            binding.root.addOnAttachToWindowListener {
                visibleItems.add(layoutPosition)
                if (viewPager?.currentItem == layoutPosition && isHomeTabActive()) {
                    videoHolders[layoutPosition]?.playVideo()
                } else {

                    videoHolders[layoutPosition]?.pauseVideo()
                }
            }

            binding.root.addOnDetachFromWindowListener {
                visibleItems.remove(layoutPosition)
                videoHolders[layoutPosition]?.pauseVideo()
            }
        }
    }

    var currentPosition = 0
    /** Lắng nghe đổi trang: pause toàn bộ, chỉ phát video đang visible trên tab Home. */
    fun attachToViewPager(viewPager: ViewPager2) {
        this.viewPager = viewPager
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                Log.d(
                    TAG,
                    "onPageSelected: position=$position, previous currentPosition=$currentPosition"
                )

                if (position < 0 || !videoHolders.containsKey(position)) {
                    Log.w(TAG, "Invalid position $position or no video holder available")
                    return
                }

                currentPosition = position

                pauseAllVideos()

                val currentHolder = videoHolders[position]
                if (currentHolder != null) {
                    if (isHomeTabActive()) {
                        Log.d(TAG, "Playing video at position $position (Home tab active)")
                        currentHolder.playVideo()
                    } else {
                        Log.d(TAG, "Skip playing at position $position (Home tab not active)")
                    }
                } else {
                    Log.e(TAG, "Failed to play video at position $position - holder is null")
                }

                Log.d(TAG, "onPageSelected: currentPosition updated to $currentPosition")
            }

            override fun onPageScrollStateChanged(state: Int) {
                Log.d(
                    TAG, "onPageScrollStateChanged: state=$state, currentPosition=$currentPosition"
                )
                when (state) {
                    ViewPager2.SCROLL_STATE_DRAGGING -> {

                        Log.d(TAG, "User dragging - pausing all videos")
                        pauseAllVideos()
                    }

                    ViewPager2.SCROLL_STATE_SETTLING -> {

                        Log.d(TAG, "Page settling - keeping videos paused")
                    }

                    ViewPager2.SCROLL_STATE_IDLE -> {

                        val currentPos = viewPager.currentItem
                        Log.d(TAG, "Page stable at position $currentPos - resuming video")

                        if (currentPos >= 0 && videoHolders.containsKey(currentPos)) {
                            currentPosition = currentPos
                            val holder = videoHolders[currentPos]
                            if (holder != null) {
                                if (isHomeTabActive()) {
                                    Log.d(
                                        TAG,
                                        "Resuming video at stable position $currentPos (Home tab active)"
                                    )
                                    holder.playVideo()
                                } else {
                                    Log.d(
                                        TAG,
                                        "Skip resuming at position $currentPos (Home tab not active)"
                                    )
                                    holder.pauseVideo()
                                }
                            } else {
                                Log.e(TAG, "Holder is null for position $currentPos")
                            }
                        } else {
                            Log.w(TAG, "Invalid position $currentPos for resuming video")
                        }
                    }
                }
            }
        })
    }

    /** Tạm dừng player khi Fragment/Activity pause hoặc rời tab Home. */
    fun onPause() {

        pauseAllVideos()
    }

    /** Phát lại video trang hiện tại khi quay về Home. */
    fun onResume() {
        viewPager?.let {

            Log.d(
                TAG,
                "onResume: currentPosition=$currentPosition, viewPager.currentItem=${it.currentItem}"
            )

            val actualCurrentPosition = it.currentItem
            currentPosition = actualCurrentPosition

            val currentHolder = videoHolders[actualCurrentPosition]
            if (currentHolder != null) {
                if (isHomeTabActive()) {
                    Log.d(
                        TAG, "Resuming video at position $actualCurrentPosition (Home tab active)"
                    )
                    currentHolder.playVideo()
                } else {
                    Log.d(
                        TAG,
                        "Skip resuming at position $actualCurrentPosition (Home tab not active)"
                    )
                    currentHolder.pauseVideo()
                }
            } else {
                Log.w(TAG, "No video holder found at position $actualCurrentPosition")

                val firstAvailablePosition = videoHolders.keys.firstOrNull()
                if (firstAvailablePosition != null) {
                    Log.d(TAG, "Falling back to first available position: $firstAvailablePosition")
                    currentPosition = firstAvailablePosition
                    if (isHomeTabActive()) {
                        videoHolders[firstAvailablePosition]?.playVideo()
                    } else {
                        videoHolders[firstAvailablePosition]?.pauseVideo()
                    }
                }
            }
        }
    }

    fun debugCurrentState() {
        Log.d(TAG, "=== DEBUG CURRENT STATE ===")
        Log.d(TAG, "currentPosition: $currentPosition")
        Log.d(TAG, "viewPager.currentItem: ${viewPager?.currentItem}")
        Log.d(TAG, "visibleItems: $visibleItems")
        Log.d(TAG, "videoHolders.keys: ${videoHolders.keys.toList()}")
        Log.d(TAG, "list.size: ${list.size}")
        Log.d(TAG, "isDataShuffled: $isDataShuffled")
        Log.d(TAG, "shuffledData.size: ${shuffledData.size}")

        val viewPagerCurrent = viewPager?.currentItem ?: -1
        if (currentPosition != viewPagerCurrent) {
            Log.w(
                TAG,
                "⚠️ INCONSISTENCY: currentPosition ($currentPosition) != viewPager.currentItem ($viewPagerCurrent)"
            )
        }

        if (!videoHolders.containsKey(currentPosition)) {
            Log.w(
                TAG,
                "⚠️ INCONSISTENCY: currentPosition ($currentPosition) not found in videoHolders"
            )
        }

        if (currentPosition >= 0 && currentPosition < list.size) {
            val currentItem = list[currentPosition]
            Log.d(TAG, "Current item: ${currentItem.filterName} (${currentItem.videoUrl})")
        } else {
            Log.w(
                TAG,
                "⚠️ INCONSISTENCY: currentPosition ($currentPosition) out of list bounds (0..${list.size - 1})"
            )
        }

        Log.d(TAG, "========================")
    }

    fun debugDataConsistency() {
        Log.d(TAG, "=== DEBUG DATA CONSISTENCY ===")
        Log.d(TAG, "List items:")
        list.forEachIndexed { index, item ->
            Log.d(TAG, "  [$index] ${item.filterName} - ${item.videoUrl}")
        }
        Log.d(TAG, "Video holders:")
        videoHolders.forEach { (position, holder) ->
            Log.d(TAG, "  [$position] Holder exists: ${holder != null}")
        }
        Log.d(TAG, "========================")
    }

    fun fixInconsistentState() {
        Log.d(TAG, "Fixing inconsistent state...")
        viewPager?.let { vp ->
            val viewPagerCurrent = vp.currentItem
            if (currentPosition != viewPagerCurrent) {
                Log.d(TAG, "Fixing currentPosition: $currentPosition -> $viewPagerCurrent")
                currentPosition = viewPagerCurrent
            }

            if (!videoHolders.containsKey(currentPosition)) {
                val firstAvailable = videoHolders.keys.firstOrNull()
                if (firstAvailable != null) {
                    Log.d(TAG, "Fixing currentPosition to first available: $firstAvailable")
                    currentPosition = firstAvailable
                }
            }
        }
    }

    private fun pauseAllVideos() {
        Log.d(TAG, "pauseAllVideos: currentPosition=$currentPosition, visibleItems=$visibleItems")
        videoHolders.values.forEach { holder ->
            holder.pauseVideo()
        }
    }

    private fun pauseAllVideosExcept(exceptPosition: Int) {
        Log.d(
            TAG,
            "pauseAllVideosExcept: exceptPosition=$exceptPosition, totalHolders=${videoHolders.size}"
        )
        videoHolders.forEach { (position, holder) ->
            if (position != exceptPosition) {
                Log.d(TAG, "Pausing video at position $position")
                holder.pauseVideo()
            } else {
                Log.d(TAG, "Keeping video at position $position playing")
            }
        }
    }

    override fun onViewRecycled(holder: ViewHolder) {
        super.onViewRecycled(holder)
        val position = holder.layoutPosition
        if (position != androidx.recyclerview.widget.RecyclerView.NO_POSITION) {
            videoHolders[position]?.release()
            videoHolders.remove(position)
        }
    }

    inner class VideoHolder(
        private val binding: ItemVideoFilterBinding, private var player: ExoPlayer?
    ) {
        private var controlsVisible = false
        private var fadeRunnable: Runnable? = null
        private var wasPlayingBeforePause = false

        fun playVideo() {
           if (isHomeTabActive()){
               player?.let {
                   if (!it.isPlaying) {
                       it.playWhenReady = true
                       binding.btnPlayPause.setImageResource(R.drawable.ic_pause_home)
                   }
               }
           }
        }

        fun pauseVideo() {
            player?.let {
                wasPlayingBeforePause = it.isPlaying
                if (it.isPlaying) {
                    it.playWhenReady = false
                    binding.btnPlayPause.setImageResource(R.drawable.ic_play_home)
                }
            }
        }

        fun resumeVideo() {
            player?.let {
                if (wasPlayingBeforePause) {
                    it.playWhenReady = true
                    binding.btnPlayPause.setImageResource(R.drawable.ic_pause_home)
                }
            }
        }

        fun togglePlayPause() {
            player?.let {
                if (it.isPlaying) {
                    pauseVideo()
                } else {
                    playVideo()
                }
            }
        }

        fun showControls() {

            fadeRunnable?.let { handler.removeCallbacks(it) }

            binding.btnPlayPause.visibility = View.VISIBLE
            binding.btnPlayPause.alpha = 1f
            controlsVisible = true

            fadeRunnable = Runnable {
                fadeOutControls()
            }
            handler.postDelayed(fadeRunnable!!, 3000)
        }

        private fun fadeOutControls() {
            if (!controlsVisible) return

            ObjectAnimator.ofFloat(binding.btnPlayPause, "alpha", 1f, 0f).apply {
                duration = 500
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        binding.btnPlayPause.visibility = View.GONE
                        controlsVisible = false
                    }
                })
                start()
            }
        }

        fun release() {
            fadeRunnable?.let { handler.removeCallbacks(it) }
            player?.release()
            player = null
        }
    }

    companion object {
        const val ORIENTATION_VERTICAL = ViewPager2.ORIENTATION_VERTICAL
    }

    fun resetShuffle() {
        Log.d(TAG, "Resetting shuffle - will shuffle again on next submitData")
        isDataShuffled = false
        shuffledData = emptyList()
    }

    fun forceNewShuffle() {
        Log.d(TAG, "Forcing new shuffle with current data")
        if (list.isNotEmpty()) {
            shuffledData = list.shuffled()
            isDataShuffled = true
            Log.d(TAG, "New shuffle applied to ${shuffledData.size} items")
        }
    }

    fun hasDataChanged(newData: List<VideoFilterItem>): Boolean {
        if (list.size != newData.size) return true

        return list.zip(newData).any { (old, new) ->
            old.videoUrl != new.videoUrl || old.filterName != new.filterName || old.accessKey != new.accessKey
        }
    }

    /** Chỉ submit khi dữ liệu thực sự đổi, tránh reset player không cần thiết. */
    fun submitDataIfChanged(newData: List<VideoFilterItem>) {
        if (hasDataChanged(newData)) {
            Log.d(TAG, "Data changed, submitting new data")
            submitData(newData)
        } else {
            Log.d(TAG, "Data unchanged, skipping submitData")
        }
    }

    private fun isHomeTabActive(): Boolean {
        return if (context is MainActivity) {
            (context as MainActivity).tabSelection == 0
        } else {
            false
        }

    }

    private fun View.addOnAttachToWindowListener(callback: () -> Unit) {
        addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                callback()
            }

            override fun onViewDetachedFromWindow(v: View) {}
        })
    }

    private fun View.addOnDetachFromWindowListener(callback: () -> Unit) {
        addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {}
            override fun onViewDetachedFromWindow(v: View) {
                callback()
            }
        })
    }
}
