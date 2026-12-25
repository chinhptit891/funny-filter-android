package com.titanbbl.funny.face.filter.game.ui.component.main.fragments

import android.view.View
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.titanbbl.funny.face.filter.game.R
import com.titanbbl.funny.face.filter.game.databinding.FragmentHomeBinding
import com.titanbbl.funny.face.filter.game.model.VideoFilterItem
import com.titanbbl.funny.face.filter.game.ui.bases.BaseFragment
import com.titanbbl.funny.face.filter.game.ui.component.main.MainActivity
import com.titanbbl.funny.face.filter.game.ui.component.main.adapter.VideoFilterAdapter
import com.titanbbl.funny.face.filter.game.ui.component.main.viewmodel.HomeViewModel
import com.titanbbl.funny.face.filter.game.utils.PermissionUtils
import com.titanbbl.funny.face.filter.game.utils.Routes
import kotlinx.coroutines.launch

/**
 * Màn Home: xem danh sách video filter mẫu dạng ViewPager dọc.
 * Người dùng vuốt để xem preview, bấm Try Now để vào màn quay tương ứng category.
 */
class HomeFragment : BaseFragment<FragmentHomeBinding>() {

    private val viewModel: HomeViewModel by viewModels { HomeViewModel.provideFactory() }
    private lateinit var videoAdapter: VideoFilterAdapter
    /** Filter đang chờ sau khi xin quyền camera/micro. */
    private var pendingFilter: VideoFilterItem? = null

    override fun getLayoutFragment(): Int = R.layout.fragment_home

    /** Khởi tạo ViewPager phát video và SwipeRefresh để tải lại danh sách. */
    override fun initViews() {
        initViewPager()
        initSwipeRefresh()
    }

    override fun onResizeViews() {

    }

    /** Tab Direction / Suggestion: đổi giao diện tab và xáo trộn danh sách filter. */
    override fun onClickViews() {
        mBinding.apply {
            tvDirection.setOnClickListener {
                tvDirection.setBackgroundResource(R.drawable.bg_underline)
                tvSuggestion.background = null
                videoAdapter.shuffleData()
            }

            tvSuggestion.setOnClickListener {
                tvSuggestion.setBackgroundResource(R.drawable.bg_underline)
                tvDirection.background = null
                videoAdapter.shuffleData()
            }
        }
    }

    /**
     * Quan sát StateFlow của HomeViewModel:
     * - videos: bind danh sách, ẩn các category không còn dùng
     * - isLoading: hiện/ẩn loading
     * - error: chuyển layout lỗi hoặc nội dung
     */
    override fun observerData() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.videos.collect { videos ->
                        if (videos.isNotEmpty()) {
                            val filteredVideos = videos.filterNot {
                                it.category == "LIP_FALL_CHALLENGE_FACE_PUZZLE" ||
                                    it.category == "LIP_FALL_CHALLENGE_ZOOM_PUZZLE" ||
                                    it.category == "WHO_YOU_LOOK_LIKE" ||
                                    it.category == "POKA_RUNNN"
                            }

                            videoAdapter.submitDataIfChanged(filteredVideos)
                        }
                    }
                }

                launch {
                    viewModel.isLoading.collect { isLoading ->
                        mBinding.apply {
                            progressBarLoading.visibility =
                                if (isLoading) View.VISIBLE else View.GONE
                            swipeRefresh.isRefreshing = isLoading
                        }
                    }
                }

                launch {
                    viewModel.error.collect { error ->
                        error?.let {
                            mBinding.apply {
                                errorLayout.visibility = View.VISIBLE
                                contentLayout.visibility = View.GONE
                            }
                        } ?: run {
                            mBinding.apply {
                                errorLayout.visibility = View.GONE
                                contentLayout.visibility = View.VISIBLE
                            }
                        }
                    }
                }
            }
        }
    }

    /** Gắn adapter ExoPlayer vào ViewPager2 dọc, mỗi trang là một video filter. */
    private fun initViewPager() {
        videoAdapter = VideoFilterAdapter { videoFilterItem ->
            handleTryNowClick(videoFilterItem)
        }
        mBinding.viewPager.apply {
            adapter = videoAdapter
            orientation = VideoFilterAdapter.ORIENTATION_VERTICAL
            offscreenPageLimit = 1
        }

        videoAdapter.attachToViewPager(mBinding.viewPager)
    }

    /** Kéo xuống để gọi lại API danh sách filter. */
    private fun initSwipeRefresh() {
        mBinding.swipeRefresh.setOnRefreshListener {
            viewModel.loadVideos()
        }
    }

    /**
     * Xử lý nút Try Now: kiểm tra quyền CAMERA + RECORD_AUDIO,
     * nếu đủ quyền thì điều hướng theo category; nếu thiếu thì xin quyền và giữ filter đang chọn.
     */
    private fun handleTryNowClick(videoFilterItem: VideoFilterItem) {
        activity?.let { activity ->
            if (PermissionUtils.hasRequiredPermissions(activity)) {
                Routes.startFilterActivity(videoFilterItem.category, activity)
            } else {
                pendingFilter = videoFilterItem
                PermissionUtils.requestRequiredPermissions(this)
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (PermissionUtils.handlePermissionsResult(requestCode, grantResults)) {
            // Sau khi cấp quyền, tiếp tục mở màn quay với filter đã chọn.
            val filter = pendingFilter
            pendingFilter = null
            val host = activity
            if (filter != null && host != null) {
                Routes.startFilterActivity(filter.category, host)
            }
        } else {
            pendingFilter = null
            activity?.let { PermissionUtils.showPermissionsDeniedMessage(it) }
        }
    }

    override fun onPause() {
        super.onPause()

        videoAdapter.debugCurrentState()

        videoAdapter.onPause()
    }

    /** Chỉ phát lại preview khi tab Home đang được chọn. */
    override fun onResume() {
        super.onResume()

        videoAdapter.fixInconsistentState()

        videoAdapter.debugCurrentState()

        if (activity is MainActivity) {
            if ((activity as MainActivity).tabSelection == 0) {
                videoAdapter.onResume()
            }
        }
    }

    override fun onStop() {
        super.onStop()

        videoAdapter.onPause()
    }

    override fun onDestroyView() {
        super.onDestroyView()

        videoAdapter.onPause()
    }

    companion object {
        fun newInstance() = HomeFragment()
    }
}
