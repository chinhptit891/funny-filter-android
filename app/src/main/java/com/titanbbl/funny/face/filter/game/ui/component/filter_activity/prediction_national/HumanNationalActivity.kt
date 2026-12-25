package com.titanbbl.funny.face.filter.game.ui.component.filter_activity.prediction_national

import android.animation.Animator
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.lifecycleScope
import com.otaliastudios.cameraview.CameraListener
import com.otaliastudios.cameraview.CameraOptions
import com.otaliastudios.cameraview.VideoResult
import com.otaliastudios.cameraview.controls.Facing
import com.otaliastudios.cameraview.controls.Mode
import com.titanbbl.funny.face.filter.game.R
import com.titanbbl.funny.face.filter.game.app.MusicManagerApp
import com.titanbbl.funny.face.filter.game.databinding.ActivityLipNationalBinding
import com.titanbbl.funny.face.filter.game.ui.bases.BaseActivity
import com.titanbbl.funny.face.filter.game.ui.bases.ext.click
import com.titanbbl.funny.face.filter.game.ui.bases.ext.goneView
import com.titanbbl.funny.face.filter.game.ui.bases.ext.invisibleView
import com.titanbbl.funny.face.filter.game.ui.bases.ext.parcelable
import com.titanbbl.funny.face.filter.game.ui.bases.ext.visibleView
import com.titanbbl.funny.face.filter.game.ui.component.custom.FlagScrollView
import com.titanbbl.funny.face.filter.game.model.PhysicalFeatureItem
import com.titanbbl.funny.face.filter.game.model.PhysicalFeatureType
import com.titanbbl.funny.face.filter.game.utils.CameraUtil.createVideoFile
import com.titanbbl.funny.face.filter.game.utils.Routes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

class HumanNationalActivity : BaseActivity<ActivityLipNationalBinding>() {

    private lateinit var flagScrollView: FlagScrollView
    private var isRecording = false
    private var hasAutoScrolledOnce = false

    private var countdownTime = 3
    private var countdownHandler: Handler? = null
    private var countdownRunnable: Runnable? = null

    private var isVideoRecording = false
    private var recordingStartTime = 0L
    private var recordingTimerHandler: Handler? = null
    private var recordingTimerRunnable: Runnable? = null

    val outputFile by lazy { createVideoFile(this) }

    var listNumBabyTexts = listOf(
        "4 Babies",
        "6 Babies",
        "8 Babies",
        "3 Babies",
        "5 Babies",
        "7 Babies",
        "9 Babies",
        "2 Babies",
    )

    val random = Random(System.currentTimeMillis())

    val babyDescriptions = getListTextBabies()

    private fun getListTextBabies(): List<String> {
        return listNumBabyTexts.shuffled(random).map { text ->
            val number = text.trim().split(" ")[0].toInt()

            val boys = random.nextInt(0, number + 1)
            val girls = number - boys

            val boyText = "$boys ${if (boys == 1) "boy" else "boys"}"
            val girlText = "$girls ${if (girls == 1) "girl" else "girls"}"

            val randomOrder = if (random.nextBoolean()) {
                "$boyText, $girlText"
            } else {
                "$girlText, $boyText"
            }

            "$number Babies → $randomOrder"
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var currentTextIndex = 0
    private val TEXT_CHANGE_INTERVAL = 300L

    private val textRunnable by lazy {
        object : Runnable {
            override fun run() {

                val currentRecordingTime = if (isRecording) {
                    (System.currentTimeMillis() - recordingStartTime) / 1000
                } else 0

                if (currentRecordingTime >= 5) {

                    Log.d("TAG", "Text animation stopped at 5 seconds")
                    return
                }

                currentTextIndex = (currentTextIndex + 1) % babyDescriptions.size
                mBinding.overlayImage.setTextWithAnimation(babyDescriptions[currentTextIndex])
                handler.postDelayed(this, TEXT_CHANGE_INTERVAL)
            }
        }
    }

    private var cameraListener = object : CameraListener() {
        override fun onCameraOpened(options: CameraOptions) {
            super.onCameraOpened(options)
        }

        override fun onVideoTaken(result: VideoResult) {
            super.onVideoTaken(result)
            Routes.startResultActivity(this@HumanNationalActivity, outputFile.absolutePath)
        }
    }

    override fun getLayoutActivity() = R.layout.activity_lip_national

    override fun initViews() {
        super.initViews()

        mBinding.tvTimeCount.goneView()
        mBinding.tvTimeRec.goneView()

        mBinding.overlayImage.setQuestion("How many babies will you get?")

        val dataIntent = intent.parcelable<PhysicalFeatureItem>("physicalFeature")

        mBinding.overlayImage.invisibleView()
        mBinding.flagScrollView.invisibleView()

        when (dataIntent?.type) {
            PhysicalFeatureType.LIPS -> {
                mBinding.ltvAction.setAnimation(R.raw.filter_lips)
                mBinding.ltvAction.speed = 0.4f
                mBinding.flagScrollView.visibleView()
            }

            PhysicalFeatureType.NOSE -> {
                mBinding.ltvAction.setAnimation(R.raw.filter_nose)
                mBinding.ltvAction.speed = 0.4f
                mBinding.flagScrollView.visibleView()
            }

            PhysicalFeatureType.HAND -> {
                mBinding.ltvAction.setAnimation(R.raw.filter_hand)
                mBinding.ltvAction.speed = 0.4f
                mBinding.overlayImage.visibleView()
            }

            else -> {

            }
        }

        setupFlagScrollView()
        setupCamera()

        mBinding.ltvAction.addAnimatorListener(object : Animator.AnimatorListener {
            override fun onAnimationStart(animation: Animator) {

                Log.d("Lottie", "Animation started")
            }

            override fun onAnimationEnd(animation: Animator) {

                Log.d("Lottie", "Animation ended")

                if (::flagScrollView.isInitialized) {
                    flagScrollView.stopRecordingScroll()
                }

                stopVideoRecording()

            }

            override fun onAnimationCancel(animation: Animator) {

                Log.d("Lottie", "Animation canceled")
            }

            override fun onAnimationRepeat(animation: Animator) {

                Log.d("Lottie", "Animation repeated")
            }
        })
    }

    private fun setupCamera() {
        try {
            mBinding.cameraView.setLifecycleOwner(this)
            mBinding.cameraView.facing = Facing.FRONT
            mBinding.cameraView.mode = Mode.VIDEO
            mBinding.cameraView.addCameraListener(cameraListener)

            if (!mBinding.cameraView.isOpened) {
                mBinding.cameraView.open()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onResume() {
        super.onResume()

        MusicManagerApp.refreshLocalMusicPaths(this)
        MusicManagerApp.getCurrentSong().apply {
            mBinding.tvFilterNameTop.text = this?.title ?: "No song selected"
        }
        listNumBabyTexts = getListTextBabies()

        resetStateOnResume()
    }

    override fun onClickViews() {
        super.onClickViews()

        mBinding.filterHeaderTop.click {
            Routes.startSelectMusicActivity(this)
        }
        mBinding.tvFilterNameTop.click {
            Routes.startSelectMusicActivity(this)
        }

        mBinding.btnCloseFilterTop?.click {
            MusicManagerApp.stopMusic()

            MusicManagerApp.clearSelectedSong()

            mBinding.tvFilterNameTop.text = getString(R.string.add_song)
        }

        mBinding.btnRecord.setOnClickListener {
            if (!isVideoRecording) {
                startCountdownBeforeRecord()

            } else {
                stopVideoRecording()
            }
        }

        mBinding.btnCamera.setOnClickListener {

            if (!isVideoRecording) {
                try {
                    mBinding.cameraView.toggleFacing()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        mBinding.ivTimer.setOnClickListener {
            if (!isVideoRecording) {

                countdownTime = when (countdownTime) {
                    3 -> 5
                    5 -> 10
                    else -> 3
                }
                mBinding.tvTimer.text = "${countdownTime}s"
            }
        }

        mBinding.btnBack.setOnClickListener {
            finish()
        }
    }

    private fun setupFlagScrollView() {
        try {
            flagScrollView = mBinding.flagScrollView
            flagScrollView.setOnFlagSelectedListener { selectedFlag ->

                if (selectedFlag.startsWith("stop_scroll_")) {

                    stopAutoScroll()
                    stopRecording()

                    val parts = selectedFlag.replace("stop_scroll_", "").split(":")
                    val flagNumber = parts[0]

                    handleFlagSelected("flat_$flagNumber")
                } else {

                    handleFlagSelected(selectedFlag)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun startSingleAutoScroll() {
        if (hasAutoScrolledOnce || !::flagScrollView.isInitialized) return

        hasAutoScrolledOnce = true

        try {
            flagScrollView.startSingleAutoScroll()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopAutoScroll() {
        try {
            if (::flagScrollView.isInitialized) {
                flagScrollView.stopAutoScroll()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun startRecording() {
        if (isRecording) return

        isRecording = true

        stopAutoScroll()

        startRecordingScroll()

    }

    private fun startRecordingScroll() {
        try {
            if (::flagScrollView.isInitialized) {
                flagScrollView.startRecordingScroll()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopRecording() {
        if (!isRecording) return

        isRecording = false

        try {
            if (::flagScrollView.isInitialized) {
                mBinding.ltvAction.pauseAnimation()
                flagScrollView.stopRecordingScroll()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

    }

    private fun handleFlagSelected(flagName: String) {

    }

    private fun startCountdownBeforeRecord() {
        try {

            mBinding.tvTimeCount.visibleView()
            mBinding.tvTimeCount.text = countdownTime.toString()
            var timeLeft = countdownTime
            countdownHandler = Handler(Looper.getMainLooper())
            countdownRunnable = object : Runnable {
                override fun run() {
                    timeLeft--
                    if (timeLeft <= 0) {
                        mBinding.tvTimeCount.goneView()
                        startVideoRecording()
                        mBinding.ltvAction.playAnimation()
                    } else {
                        mBinding.tvTimeCount.text = timeLeft.toString()
                        countdownHandler?.postDelayed(this, 1000)
                    }
                }
            }
            countdownHandler?.postDelayed(countdownRunnable!!, 1000)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun startVideoRecording() {

        if (!hasAutoScrolledOnce && ::flagScrollView.isInitialized) {
            startSingleAutoScroll()
        }

        if (!isRecording) {
            startRecording()
        }

        isVideoRecording = true
        recordingStartTime = System.currentTimeMillis()
        mBinding.tvTimeRec.visibleView()
        mBinding.tvTimeRec.text = "00:00"

        disableMusicSelectionButtons()

        try {
            val currentSong = MusicManagerApp.getCurrentSong()
            if (currentSong != null) {
                MusicManagerApp.playMusic(this) {}
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        recordingTimerHandler = Handler(Looper.getMainLooper())
        recordingTimerRunnable = object : Runnable {
            override fun run() {
                val elapsed = (System.currentTimeMillis() - recordingStartTime) / 1000
                val minutes = elapsed / 60
                val seconds = elapsed % 60
                mBinding.tvTimeRec.text = String.format("%02d:%02d", minutes, seconds)
                if (isVideoRecording) {
                    recordingTimerHandler?.postDelayed(this, 1000)
                }
            }
        }
        recordingTimerHandler?.post(recordingTimerRunnable!!)

        val dataIntent = intent.parcelable<PhysicalFeatureItem>("physicalFeature")
        if (dataIntent?.type == PhysicalFeatureType.HAND) {

            currentTextIndex = 0
            handler.post(textRunnable)
        }

        try {

            mBinding.cameraView.takeVideoSnapshot(outputFile)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopVideoRecording() {
        isVideoRecording = false
        mBinding.tvTimeRec.goneView()

        enableMusicSelectionButtons()

        try {
            MusicManagerApp.stopMusic()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        recordingTimerRunnable?.let { runnable ->
            recordingTimerHandler?.removeCallbacks(runnable)
        }
        recordingTimerHandler = null
        recordingTimerRunnable = null

        val dataIntent = intent.parcelable<PhysicalFeatureItem>("physicalFeature")
        if (dataIntent?.type == PhysicalFeatureType.HAND) {
            handler.removeCallbacks(textRunnable)
        }

        try {
            lifecycleScope.launch(Dispatchers.IO) {
                delay(1000)
                withContext(Dispatchers.Main) {
                    mBinding.cameraView.stopVideo()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        stopRecording()
    }

    private fun disableMusicSelectionButtons() {
        try {
            mBinding.filterHeaderTop.isClickable = false
            mBinding.filterHeaderTop.isFocusable = false
            mBinding.filterHeaderTop.alpha = 0.5f

            mBinding.tvFilterNameTop.isClickable = false
            mBinding.tvFilterNameTop.isFocusable = false
            mBinding.tvFilterNameTop.alpha = 0.5f

            mBinding.btnCloseFilterTop?.isClickable = false
            mBinding.btnCloseFilterTop?.isFocusable = false
            mBinding.btnCloseFilterTop?.alpha = 0.5f
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun enableMusicSelectionButtons() {
        try {
            mBinding.filterHeaderTop.isClickable = true
            mBinding.filterHeaderTop.isFocusable = true
            mBinding.filterHeaderTop.alpha = 1.0f

            mBinding.tvFilterNameTop.isClickable = true
            mBinding.tvFilterNameTop.isFocusable = true
            mBinding.tvFilterNameTop.alpha = 1.0f

            mBinding.btnCloseFilterTop?.isClickable = true
            mBinding.btnCloseFilterTop?.isFocusable = true
            mBinding.btnCloseFilterTop?.alpha = 1.0f
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun resetStateOnResume() {
        try {

            stopAutoScroll()
            if (::flagScrollView.isInitialized) {
                flagScrollView.stopRecordingScroll()
            }

            try {
                MusicManagerApp.stopMusic()
            } catch (e: Exception) {
                e.printStackTrace()
            }

            countdownRunnable?.let { runnable ->
                countdownHandler?.removeCallbacks(runnable)
            }
            countdownHandler = null
            countdownRunnable = null

            recordingTimerRunnable?.let { runnable ->
                recordingTimerHandler?.removeCallbacks(runnable)
            }
            recordingTimerHandler = null
            recordingTimerRunnable = null

            handler.removeCallbacks(textRunnable)
            mBinding.overlayImage.setTextWithAnimation("???")

            isRecording = false
            isVideoRecording = false
            hasAutoScrolledOnce = false
            currentTextIndex = 0

            mBinding.tvTimeCount.goneView()
            mBinding.tvTimeRec.goneView()

            enableMusicSelectionButtons()

            try {
                mBinding.ltvAction.pauseAnimation()
                mBinding.ltvAction.progress = 0f
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onDestroy() {

        try {
            stopAutoScroll()

            countdownRunnable?.let { runnable ->
                countdownHandler?.removeCallbacks(runnable)
            }
            recordingTimerRunnable?.let { runnable ->
                recordingTimerHandler?.removeCallbacks(runnable)
            }

            handler.removeCallbacks(textRunnable)

            if (mBinding.cameraView.isOpened) {
                mBinding.cameraView.close()
            }

            if (::flagScrollView.isInitialized) {
                flagScrollView.cleanup()
            }

            enableMusicSelectionButtons()

            countdownHandler = null
            countdownRunnable = null
            recordingTimerHandler = null
            recordingTimerRunnable = null
        } catch (e: Exception) {
            e.printStackTrace()
        }

        super.onDestroy()
    }

}
