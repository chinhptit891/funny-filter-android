package com.titanbbl.funny.face.filter.game.ui.component.filter_activity.draw.activity

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.DisplayMetrics
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.otaliastudios.cameraview.CameraListener
import com.otaliastudios.cameraview.CameraOptions
import com.otaliastudios.cameraview.CameraView
import com.otaliastudios.cameraview.VideoResult
import com.otaliastudios.cameraview.controls.Facing
import com.otaliastudios.cameraview.frame.Frame
import com.otaliastudios.cameraview.frame.FrameProcessor
import com.otaliastudios.cameraview.CameraException

import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.titanbbl.funny.face.filter.game.R
import com.titanbbl.funny.face.filter.game.databinding.ActivityDrawByNoseBinding
import com.titanbbl.funny.face.filter.game.app.MusicManagerApp
import com.titanbbl.funny.face.filter.game.ui.bases.BaseActivity
import com.titanbbl.funny.face.filter.game.ui.component.filter_activity.draw.viewmodel.DrawByNoseViewModel
import com.titanbbl.funny.face.filter.game.ui.component.music.SelectMusicActivity
import com.titanbbl.funny.face.filter.game.utils.CameraUtil.createVideoFile
import com.titanbbl.funny.face.filter.game.utils.Routes
import com.bumptech.glide.Glide
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceContour
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Màn quay DIY Draw bằng mũi: ML Kit Face Detection lấy landmark mũi,
 * vẽ nét theo chuyển động rồi ghi video snapshot.
 */
class DrawByNoseActivity : BaseActivity<ActivityDrawByNoseBinding>() {

    companion object {
        private const val TAG = "DrawByNoseActivity"
        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        private const val DEFAULT_RECORDING_DURATION = 30
    }

    private val viewModel: DrawByNoseViewModel by viewModels()

    private lateinit var cameraExecutor: ExecutorService
    private var isRecording = false
    private var frameSkipCounter = 0
    private val FRAME_SKIP_RATE = 2

    private var screenWidth = 0
    private var screenHeight = 0

    private var currentFacing = Facing.FRONT

    private var countDownTimer: CountDownTimer? = null
    private var recordingTimer: CountDownTimer? = null
    private var recordingStartTime = 0L
    private var recordingElapsedTime = 0L
    private var selectedTimerDuration = 3
    private var selectedRecordingDuration = DEFAULT_RECORDING_DURATION

    private var isDrawingEnabled = false

    private var rawNoseX = 0f
    private var rawNoseY = 0f
    private var convertedNoseX = 0f
    private var convertedNoseY = 0f
    private var frameWidth = 0
    private var frameHeight = 0
    private var cameraRotation = 0
    private val handler = Handler(Looper.getMainLooper())
    private val debugUpdateRunnable = object : Runnable {
        override fun run() {
            updateDebugInfo()
            handler.postDelayed(this, 500)
        }
    }

    private var isCameraSetup = false
    private var hasNavigatedToResult = false

    private val outputFile: File by lazy { createVideoFile(this) }

    private val faceDetector by lazy {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
            .setMinFaceSize(0.15f)
            .build()
        FaceDetection.getClient(options)
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.all { it.value }) {

            setupCamera()
        } else {

            showPermissionSettingsDialog()
        }
    }

    override fun getLayoutActivity(): Int = R.layout.activity_draw_by_nose

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        checkAndRequestPermissions()
    }

    override fun requestWindow() {

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun initViews() {

        try {
            val displayMetrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getMetrics(displayMetrics)
            screenWidth = displayMetrics.widthPixels
            screenHeight = displayMetrics.heightPixels
        } catch (e: Exception) {
            Log.e(TAG, "Error getting screen dimensions", e)

            screenWidth = 1080
            screenHeight = 1920
        }

        Log.d(TAG, "Screen dimensions: $screenWidth x $screenHeight")

        mBinding.viewModel = viewModel
        mBinding.lifecycleOwner = this

        mBinding.tvTimer.text = "${selectedTimerDuration}s"

        MusicManagerApp.init(this)

        setupCameraView()
        observeViewModel()

        handler.post(debugUpdateRunnable)
    }

    override fun onClickViews() {

        mBinding.btnBack.setOnClickListener {
            if (isRecording) {
                stopRecording()
            }
            finish()
        }

        mBinding.btnClearMusic.setOnClickListener {

            MusicManagerApp.stopMusic()

            MusicManagerApp.clearSelectedSong()

            mBinding.tvFilterNameTop.text = getString(R.string.add_song)

        }

        mBinding.btnCamera?.setOnClickListener {
            if (!isRecording) {
                flipCamera()
            } else {
                Toast.makeText(this, "Cannot switch camera while recording", Toast.LENGTH_SHORT).show()
            }
        }

        mBinding.ivTimer.setOnClickListener {
            if (!isRecording) {
                selectedTimerDuration = when (selectedTimerDuration) {
                    3 -> 5
                    5 -> 10
                    else -> 3
                }
                mBinding.tvTimer.text = "${selectedTimerDuration}s"
            } else {
                Toast.makeText(this, "Cannot change timer while recording", Toast.LENGTH_SHORT).show()
            }
        }

        mBinding.btnRecord.setOnClickListener {
            toggleRecording()
        }

        mBinding.tvFilterNameTop.setOnClickListener {
            if (isRecording) {
                Toast.makeText(this, "Cannot change music while recording", Toast.LENGTH_SHORT).show()
            } else {
                startActivity(Intent(this, SelectMusicActivity::class.java))
            }
        }

        mBinding.btnCamera?.setOnClickListener {
            if (!isRecording) {
                testMusicPlayback()
            } else {
                Toast.makeText(this, "Cannot test music while recording", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun flipCamera() {
        try {

            mBinding.cameraView.close()

            isCameraSetup = false

            currentFacing = if (currentFacing == Facing.FRONT) {
                Facing.BACK
            } else {
                Facing.FRONT
            }

            setupCamera()

            Toast.makeText(this, "Camera switched", Toast.LENGTH_SHORT).show()
            Log.d(TAG, "Camera switched to: ${if (currentFacing == Facing.FRONT) "FRONT" else "BACK"}")
        } catch (e: Exception) {
            Log.e(TAG, "Error flipping camera", e)
            Toast.makeText(this, "Error switching camera", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showTimerOptions() {

        val options = arrayOf("3s", "5s", "10s")
        val builder = android.app.AlertDialog.Builder(this)
        builder.setTitle("Select Timer Duration")
        builder.setItems(options) { _, which ->
            selectedTimerDuration = when (which) {
                0 -> 3
                1 -> 5
                2 -> 10
                else -> 3
            }
            mBinding.tvTimer.text = "${selectedTimerDuration}s"
            Toast.makeText(this, "Timer set to ${selectedTimerDuration}s", Toast.LENGTH_SHORT).show()
        }
        builder.show()
    }

    private fun toggleRecording() {
        if (isRecording) {
            stopRecording()
        } else {
            startRecordingWithTimer()
        }
    }

    private fun startRecordingWithTimer() {

        mBinding.tvCountdown.visibility = View.VISIBLE

        Glide.with(this).load(R.drawable.ic_record_stop).into(mBinding.btnRecord)
        mBinding.tvCountdown.text = selectedTimerDuration.toString()

        countDownTimer = object : CountDownTimer((selectedTimerDuration * 1000 + 1000).toLong(), 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val secondsRemaining = (millisUntilFinished / 1000).toInt()
                mBinding.tvCountdown.text = secondsRemaining.toString()
            }

            override fun onFinish() {

                mBinding.tvCountdown.visibility = View.GONE

                startRecording()
            }
        }.start()
    }

    private fun startRecording() {
        try {

            resetRecordingState()

            val currentSong = MusicManagerApp.getCurrentSong()
            if (currentSong != null) {
                Log.d(TAG, "Starting music playback for song: ${currentSong.title}")
                Log.d(TAG, "Song URL: ${currentSong.url}")

                if (MusicManagerApp.isLocalMusicAvailable(this, currentSong)) {
                    val localPath = MusicManagerApp.getCurrentLocalMusicPath(this)
                    Log.d(TAG, "Local music available at: $localPath")
                } else {
                    Log.d(TAG, "No local music available, will use URL")
                }

                MusicManagerApp.playMusic(this, {})
            } else {
                Log.w(TAG, "No song selected for music playback")
            }

            isRecording = true
            hasNavigatedToResult = false
            isDrawingEnabled = true
            recordingStartTime = System.currentTimeMillis()

            mBinding.tvTimeRec.text = "00:00"

            mBinding.drawingView.clearDrawing()

            updateRecordingUI(true)

            mBinding.cameraView.takeVideoSnapshot(outputFile)

            startRecordingTimer()

            Toast.makeText(this, "Recording started - Draw with your nose! Press stop to finish", Toast.LENGTH_SHORT).show()

        } catch (e: Exception) {
            Log.e(TAG, "Failed to start recording", e)
            Toast.makeText(this, "Failed to start recording", Toast.LENGTH_SHORT).show()
            resetRecordingState()
        }
    }

    private fun stopRecording() {
        try {
            Glide.with(this).load(R.drawable.ic_record).into(mBinding.btnRecord)
            MusicManagerApp.stopMusic()
            isRecording = false
            isDrawingEnabled = false

            countDownTimer?.cancel()
            recordingTimer?.cancel()

            mBinding.cameraView.stopVideo()

            mBinding.drawingView.clearDrawing()
            viewModel.setDrawing(false)

            Toast.makeText(this, "Recording stopped", Toast.LENGTH_SHORT).show()

        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop recording", e)
            Toast.makeText(this, "Failed to stop recording", Toast.LENGTH_SHORT).show()
        }

        resetRecordingState()
    }

    private fun startRecordingTimer() {
        recordingTimer = object : CountDownTimer(Long.MAX_VALUE, 100) {
            override fun onTick(millisUntilFinished: Long) {
                recordingElapsedTime = System.currentTimeMillis() - recordingStartTime
                updateRecordingTimeDisplay()
            }

            override fun onFinish() {

            }
        }.start()
    }

    private fun updateRecordingTimeDisplay() {
        val totalSeconds = recordingElapsedTime / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        val timeString = String.format("%02d:%02d", minutes, seconds)

        mBinding.tvTimeRec.text = timeString
    }

    private fun updateRecordingUI(isRecording: Boolean) {
        if (isRecording) {

            mBinding.btnRecord.alpha = 0.8f
            mBinding.filterHeaderTop?.alpha = 0.9f
        } else {
            mBinding.btnRecord.alpha = 1.0f
            mBinding.filterHeaderTop?.alpha = 1.0f
        }
    }

    private fun resetRecordingState() {
        isRecording = false
        isDrawingEnabled = false

        countDownTimer?.cancel()
        recordingTimer?.cancel()

        recordingStartTime = 0L
        recordingElapsedTime = 0L

        updateRecordingUI(false)
        mBinding.tvTimer.text = "${selectedTimerDuration}s"
        mBinding.tvTimeRec.text = "00:00"
        mBinding.tvCountdown.visibility = View.GONE

        mBinding.drawingView.clearDrawing()
        viewModel.setDrawing(false)

        hasNavigatedToResult = false

        Log.d(TAG, "Recording state reset completed")
    }

    private fun updateDebugInfo() {
        try {
            val debugInfo = """
                Screen: ${screenWidth}x${screenHeight}
                Frame: ${frameWidth}x${frameHeight} (${if (currentFacing == Facing.FRONT) "Front" else "Back"})
                Rotation: ${cameraRotation}°
                Recording: ${if (isRecording) "YES" else "NO"}

                Nose (raw): ${rawNoseX.toInt()}, ${rawNoseY.toInt()}
                Nose (converted): ${convertedNoseX.toInt()}, ${convertedNoseY.toInt()}

                View: ${mBinding.drawingView.width}x${mBinding.drawingView.height}
            """.trimIndent()

            Log.d(TAG, debugInfo)
        } catch (e: Exception) {
            Log.e(TAG, "Error updating debug info", e)
        }
    }

    private fun setupCameraView() {
        try {
            if (allPermissionsGranted()) {
                setupCamera()
            } else {
                requestPermissions()
            }

            cameraExecutor = Executors.newSingleThreadExecutor()
        } catch (e: Exception) {
            Log.e(TAG, "Error setting up camera", e)
        }
    }

    private fun observeViewModel() {
        try {

            viewModel.currentPoint.observe(this) { point ->
                try {

                    val shouldDraw = isDrawingEnabled || viewModel.drawingMode.value == true
                    mBinding.drawingView.updateDrawing(point, shouldDraw)

                    point?.let {
                        convertedNoseX = it.x
                        convertedNoseY = it.y

                        Log.d(TAG, "Nose position in VIEW coordinates: x=${it.x}, y=${it.y}")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error updating drawing", e)
                }
            }

            viewModel.shouldClearDrawing.observe(this) { shouldClear ->
                try {
                    if (shouldClear) {
                        mBinding.drawingView.clearDrawing()
                        viewModel.clearDrawingComplete()
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error clearing drawing", e)
                }
            }

            viewModel.drawingMode.observe(this) { isDrawingMode ->
                try {

                    Log.d(TAG, "Drawing mode changed: $isDrawingMode")
                } catch (e: Exception) {
                    Log.e(TAG, "Error updating drawing mode", e)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error observing view model", e)
        }
    }

    private fun setupCamera() {
        try {

            if (isCameraSetup) {
                Log.d(TAG, "Camera already setup, skipping...")
                return
            }

            mBinding.cameraView.facing = currentFacing

            mBinding.cameraView.clearFrameProcessors()
            mBinding.cameraView.clearCameraListeners()
            mBinding.cameraView.addFrameProcessor { frame ->
                processFrame(frame)
            }

            mBinding.cameraView.addCameraListener(object : CameraListener() {
                override fun onVideoTaken(result: VideoResult) {
                    Log.d(TAG, "Video recording completed: ${result.file.absolutePath}")

                    runOnUiThread {

                        Log.d(TAG, "onVideoTaken: Processing video completion")
                        if (!hasNavigatedToResult) {
                            hasNavigatedToResult = true
                            Routes.startResultActivity(this@DrawByNoseActivity, outputFile.absolutePath)
                        } else {
                            Log.d(TAG, "Result navigation already performed, skipping duplicate.")
                        }
                    }
                }

                override fun onVideoRecordingStart() {
                    Log.d(TAG, "Video recording started")
                }

                override fun onVideoRecordingEnd() {
                    Log.d(TAG, "Video recording ended")
                }

                override fun onCameraOpened(options: CameraOptions) {
                    Log.d(TAG, "Camera opened successfully")
                }

                override fun onCameraError(exception: CameraException) {
                    Log.e(TAG, "Camera error", exception)
                    runOnUiThread {
                        Toast.makeText(this@DrawByNoseActivity, "Camera error: ${exception.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            })

            mBinding.cameraView.open()

            isCameraSetup = true

            Log.d(TAG, "Camera setup completed with ${if (currentFacing == Facing.BACK) "BACK" else "FRONT"} camera")

        } catch (e: Exception) {
            Log.e(TAG, "Error setting up camera", e)
        }
    }

    private fun processFrame(frame: Frame) {
        try {

            if (!isRecording) {
                return
            }

            frameSkipCounter++
            if (frameSkipCounter % FRAME_SKIP_RATE != 0) return

            val data = frame.getData<ByteArray>()
            frameWidth = frame.size.width
            frameHeight = frame.size.height
            cameraRotation = frame.rotationToUser

            cameraExecutor.execute {
                try {
                    val image = InputImage.fromByteArray(
                        data,
                        frameWidth,
                        frameHeight,
                        cameraRotation,
                        InputImage.IMAGE_FORMAT_NV21
                    )

                    faceDetector.process(image)
                        .addOnSuccessListener { faces ->
                            faces.firstOrNull()?.let { face ->
                                val noseContour = face.getContour(FaceContour.NOSE_BOTTOM)
                                if (noseContour != null && noseContour.points.isNotEmpty()) {
                                    val noseTip = noseContour.points[noseContour.points.size / 2]

                                    rawNoseX = noseTip.x
                                    rawNoseY = noseTip.y

                                    val viewWidth = mBinding.drawingView.width.toFloat()
                                    val viewHeight = mBinding.drawingView.height.toFloat()

                                    if (viewWidth <= 0 || viewHeight <= 0) return@addOnSuccessListener

                                    var finalX = rawNoseX

                                    if (currentFacing == Facing.FRONT) {
                                        finalX = viewWidth - rawNoseX
                                    }

                                    val finalY = rawNoseY

                                    runOnUiThread {
                                        viewModel.updateNosePosition(finalX, rawNoseY)
                                        viewModel.setDrawing(true)

                                        if (frameSkipCounter % 5 == 0) {
                                            Log.d(TAG, "SIMPLE MAPPING - Frame: ${frameWidth}x${frameHeight}, " +
                                                    "View: ${viewWidth.toInt()}x${viewHeight.toInt()}, " +
                                                    "Raw: (${rawNoseX.toInt()}, ${rawNoseY.toInt()}), " +
                                                    "Final: (${finalX.toInt()}, ${finalY.toInt()}), " +
                                                    "Camera: $currentFacing")
                                        }
                                    }
                                }
                            } ?: run {
                                runOnUiThread {
                                    viewModel.setDrawing(false)
                                }
                            }
                        }
                        .addOnFailureListener { e ->
                            Log.e(TAG, "Face detection failed", e)
                            runOnUiThread {
                                viewModel.setDrawing(false)
                            }
                        }
                } catch (e: Exception) {
                    Log.e(TAG, "Error processing frame data", e)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error accessing frame", e)
        }
    }

    private fun checkAndRequestPermissions() {
        when {
            allPermissionsGranted() -> {
                setupCamera()
            }
            shouldShowRequestPermissionRationale() -> {
                showPermissionExplanationDialog()
            }
            else -> {
                requestPermissions()
            }
        }
    }

    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED
    }

    private fun shouldShowRequestPermissionRationale() = REQUIRED_PERMISSIONS.any {
        ActivityCompat.shouldShowRequestPermissionRationale(this, it)
    }

    private fun requestPermissions() {
        requestPermissionLauncher.launch(REQUIRED_PERMISSIONS)
    }

    private fun showPermissionExplanationDialog() {
        android.app.AlertDialog.Builder(this)
            .setTitle("Permissions Required")
            .setMessage("Camera and audio permissions are required for this feature to work.")
            .setPositiveButton("Grant") { _, _ ->
                requestPermissions()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
                finish()
            }
            .show()
    }

    private fun showPermissionSettingsDialog() {
        android.app.AlertDialog.Builder(this)
            .setTitle("Permissions Required")
            .setMessage("Please grant camera and audio permissions in Settings to use this feature.")
            .setPositiveButton("Settings") { _, _ ->
                openAppSettings()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
                finish()
            }
            .show()
    }

    private fun openAppSettings() {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            startActivity(this)
        }
    }

    private fun testMusicPlayback() {
        try {
            val currentSong = MusicManagerApp.getCurrentSong()
            if (currentSong != null) {
                Log.d(TAG, "=== MUSIC DEBUG INFO ===")
                Log.d(TAG, "Song: ${currentSong.title}")
                Log.d(TAG, "URL: ${currentSong.url}")
                Log.d(TAG, "Local available: ${MusicManagerApp.isLocalMusicAvailable(this, currentSong)}")

                val localPath = MusicManagerApp.getCurrentLocalMusicPath(this)
                Log.d(TAG, "Local path: $localPath")

                MusicManagerApp.playMusic(this) {
                    Log.d(TAG, "Music playback completed")
                }

                Toast.makeText(this, "Testing music playback...", Toast.LENGTH_SHORT).show()
            } else {
                Log.w(TAG, "No song selected")
                Toast.makeText(this, "No song selected", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error testing music playback", e)
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setKeepScreenOn(keepScreenOn: Boolean) {
        if (keepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            Log.d(TAG, "Keep screen on mode enabled")
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            Log.d(TAG, "Keep screen on mode disabled")
        }
    }

    override fun onPause() {
        super.onPause()
        if (isRecording) {
            stopRecording()
        }

        mBinding.cameraView.close()

        isCameraSetup = false

        setKeepScreenOn(false)
    }

    override fun onResume() {
        super.onResume()

        if (allPermissionsGranted()) {

            if (!isCameraSetup) {
                setupCamera()
            } else {
                mBinding.cameraView.open()
            }
        }

        setKeepScreenOn(true)

        MusicManagerApp.refreshLocalMusicPaths(this)

        resetToInitialState()

        MusicManagerApp.getCurrentSong().apply {
            mBinding.tvFilterNameTop.text = this?.title ?: "No song selected"
        }
    }

    private fun resetToInitialState() {

        selectedTimerDuration = 3
        selectedRecordingDuration = DEFAULT_RECORDING_DURATION

        isRecording = false
        isDrawingEnabled = false
        hasNavigatedToResult = false

        recordingStartTime = 0L
        recordingElapsedTime = 0L

        countDownTimer?.cancel()
        recordingTimer?.cancel()

        mBinding.tvTimer.text = "${selectedTimerDuration}s"
        mBinding.tvCountdown.visibility = View.GONE
        mBinding.tvTimeRec.text = "00:00"

        Glide.with(this).load(R.drawable.ic_record).into(mBinding.btnRecord)

        mBinding.drawingView.clearDrawing()
        viewModel.setDrawing(false)

        updateRecordingUI(false)

        Log.d(TAG, "Reset to initial state completed")
    }

    override fun onDestroy() {
        super.onDestroy()

        countDownTimer?.cancel()
        recordingTimer?.cancel()

        handler.removeCallbacks(debugUpdateRunnable)

        mBinding.cameraView.clearFrameProcessors()
        mBinding.cameraView.clearCameraListeners()
        mBinding.cameraView.close()
        mBinding.cameraView.destroy()

        isCameraSetup = false

        if (::cameraExecutor.isInitialized) {
            cameraExecutor.shutdown()
        }

        try {
            faceDetector.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing face detector", e)
        }
    }
}
