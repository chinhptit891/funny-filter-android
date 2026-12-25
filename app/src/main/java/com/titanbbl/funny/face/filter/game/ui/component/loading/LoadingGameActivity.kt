package com.titanbbl.funny.face.filter.game.ui.component.loading

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Intent
import android.view.animation.LinearInterpolator
import android.widget.ProgressBar
import com.titanbbl.funny.face.filter.game.R
import com.titanbbl.funny.face.filter.game.databinding.ActivityLoadingGameBinding
import com.titanbbl.funny.face.filter.game.app.AppConstants
import com.titanbbl.funny.face.filter.game.model.api.PredictionResponseItem
import com.titanbbl.funny.face.filter.game.ui.bases.BaseActivity
import com.titanbbl.funny.face.filter.game.ui.component.filter_activity.prediction.PredictionActivity
import com.titanbbl.funny.face.filter.game.model.PhysicalFeatureItem
import com.titanbbl.funny.face.filter.game.model.PhysicalFeatureType
import com.titanbbl.funny.face.filter.game.utils.Routes
import com.titanbbl.funny.face.filter.game.utils.parcelable

/**
 * Màn loading trung gian sau Try Now / chọn game.
 * Đọc KEY_CATEGORY rồi mở đúng Activity quay filter tương ứng.
 */
class LoadingGameActivity : BaseActivity<ActivityLoadingGameBinding>() {

    override fun getLayoutActivity(): Int {
        return R.layout.activity_loading_game
    }

    /** Chạy progress 5 giây rồi điều hướng theo KEY_CATEGORY. */
    override fun initViews() {
        super.initViews()
        animateProgressBar(mBinding.customProgressBar){
            val type = intent.getStringExtra(AppConstants.KEY_CATEGORY) ?: ""
            moveActivityLoading(type)
            finish()
        }
    }

    /**
     * Map category sang màn quay:
     * DIY Draw, Physical Features, Face Delay, Prediction.
     */
    fun moveActivityLoading(type: String) {
        when (type) {
            "DIY_DRAW_CHALLENGE_USE_NOSE" -> {
                Routes.startDrawByNoseActivity(this)
            }

            "DIY_DRAW_CHALLENGE_USE_FINGER" -> {
                Routes.startDrawByHandDetectActivity(this)
            }

            "DIY_DRAW_CHALLENGE_DRAWING" -> {
                Routes.startDrawActivity(this)
            }

            "PHYSICAL_FEATURES_LIP" -> {
                Routes.startNationalActivity(
                    this, PhysicalFeatureItem(
                        id = 1,
                        type = PhysicalFeatureType.LIPS,
                        title = "LIPS",
                        imageRes = R.drawable.physical_lip,
                        overlayImageRes = null
                    )
                )
            }

            "PHYSICAL_FEATURES_NOSE" -> {
                Routes.startNationalActivity(
                    this, PhysicalFeatureItem(
                        id = 2,
                        type = PhysicalFeatureType.NOSE,
                        title = "NOSE",
                        imageRes = R.drawable.physical_nose,
                        overlayImageRes = null
                    )
                )
            }

            "FACE_DELAY_VERTICAL" -> {
                Routes.startTimeDelayActivityVertical(this)
            }

            "FACE_DELAY_GRID" -> {
                Routes.startTimeDelayActivityGrid(this)
            }

            "PHYSICAL_FEATURES_HAND" -> {
                Routes.startNationalActivity(
                    this, PhysicalFeatureItem(
                        id = 3,
                        type = PhysicalFeatureType.HAND,
                        title = "HAND",
                        imageRes = R.drawable.physical_hand,
                        overlayImageRes = null
                    )
                )
            }

            else -> {
                val item =
                    intent.parcelable<PredictionResponseItem>(AppConstants.KEY_PREDICTION_ITEM)
                val intent = Intent(this, PredictionActivity::class.java)
                intent.putExtra(AppConstants.KEY_PREDICTION_ITEM, item)
                startActivity(intent)
            }
        }
    }

    override fun onClickViews() {
        super.onClickViews()
    }

    fun animateProgressBar(progressBar: ProgressBar, onEnd: (() -> Unit)? = null) {
        val animator = ValueAnimator.ofInt(0, 100)
        animator.duration = 5000L
        animator.interpolator = LinearInterpolator()

        animator.addUpdateListener { animation ->
            val progress = animation.animatedValue as Int
            progressBar.progress = progress
        }

        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                super.onAnimationEnd(animation)
                onEnd?.invoke()
            }
        })

        animator.start()
    }
}
