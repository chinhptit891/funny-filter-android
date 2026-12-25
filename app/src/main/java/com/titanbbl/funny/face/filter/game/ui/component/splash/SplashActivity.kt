package com.titanbbl.funny.face.filter.game.ui.component.splash

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.view.animation.LinearInterpolator
import android.widget.ImageView
import android.widget.ProgressBar
import com.titanbbl.funny.face.filter.game.R
import com.titanbbl.funny.face.filter.game.databinding.ActivitySplashBinding
import com.titanbbl.funny.face.filter.game.ui.bases.BaseActivity
import com.titanbbl.funny.face.filter.game.utils.Routes

/**
 * Màn khởi động: hiện logo, chạy thanh tiến trình rồi vào MainActivity.
 */
class SplashActivity : BaseActivity<ActivitySplashBinding>() {

    override fun getLayoutActivity() = R.layout.activity_splash

    override fun initViews() {
        super.initViews()

        val imageView = findViewById<ImageView>(R.id.img_background)

        val rotateAnimation = ObjectAnimator.ofFloat(imageView, "rotation", 0f, 360f).apply {
            duration = 3600
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
        }

        rotateAnimation.start()

        animateProgressBar(mBinding.customProgressBar) {
            Routes.startMainActivity(this@SplashActivity)
            finish()
        }
    }

    fun animateProgressBar(progressBar: ProgressBar, onEnd: (() -> Unit)? = null) {
        val animator = ValueAnimator.ofInt(0, 100)
        animator.duration = 3000L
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
