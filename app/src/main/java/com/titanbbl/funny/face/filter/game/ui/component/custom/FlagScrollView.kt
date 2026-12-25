package com.titanbbl.funny.face.filter.game.ui.component.custom

import android.content.Context
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import com.titanbbl.funny.face.filter.game.R
import kotlin.random.Random

class FlagScrollView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : HorizontalScrollView(context, attrs, defStyleAttr) {

    private val flagContainer: LinearLayout
    private val flagViews = mutableListOf<ImageView>()
    private var selectedPosition = 0
    private var isScrolling = false
    private var onFlagSelectedListener: ((String) -> Unit)? = null

    private var autoScrollHandler: Handler? = null
    private var autoScrollRunnable: Runnable? = null
    private var isAutoScrolling = false

    init {

        flagContainer = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.MATCH_PARENT
            )
        }
        addView(flagContainer)

        setupFlags()

        isHorizontalScrollBarEnabled = false

        post {
            scrollTo(getItemPosition(5), 0)
        }
    }

    private fun setupFlags() {
        val availableFlags = mutableListOf<String>()

        try {
            val assetFiles = context.assets.list("flat_natitional") ?: emptyArray()
            for (file in assetFiles) {
                if (file.endsWith(".png")) {
                    availableFlags.add(file)
                }
            }
            availableFlags.sort()
        } catch (e: Exception) {
            e.printStackTrace()

            for (i in 1..64) {
                availableFlags.add("flat_$i.png")
            }
        }

        val paddingStart = availableFlags.takeLast(5)
        for (flagName in paddingStart) {
            addFlagView(flagName, false)
        }

        for (flagName in availableFlags) {
            addFlagView(flagName, true)
        }

        val paddingEnd = availableFlags.take(5)
        for (flagName in paddingEnd) {
            addFlagView(flagName, false)
        }
    }

    private fun addFlagView(flagName: String, isMainFlag: Boolean) {
        val flagView = LayoutInflater.from(context).inflate(R.layout.item_flag_simple, flagContainer, false) as ImageView

        loadFlagImage(flagView, flagName)

        flagView.setOnClickListener {
            val position = flagViews.indexOf(flagView)
            stopAutoScroll()
            setSelectedPosition(position)
            centerOnPosition(position)

            val realIndex = getRealPosition(position) + 1
            onFlagSelectedListener?.invoke("stop_scroll_${realIndex}:${position}")
        }

        flagContainer.addView(flagView)
        flagViews.add(flagView)
    }

    private fun loadFlagImage(imageView: ImageView, flagName: String) {
        try {
            val inputStream = context.assets.open("flat_natitional/$flagName")
            val drawable = Drawable.createFromStream(inputStream, null)
            imageView.setImageDrawable(drawable)
            inputStream.close()
        } catch (e: Exception) {
            e.printStackTrace()
            imageView.setImageResource(R.drawable.ic_launcher_background)
        }
    }

    private fun getItemPosition(index: Int): Int {
        if (index >= flagViews.size || index < 0) return 0

        val itemWidth = context.resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._50sdp)
        val marginHorizontal = context.resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._4sdp)
        return index * (itemWidth + marginHorizontal * 2)
    }

    private fun centerOnPosition(position: Int) {
        post {
            val itemPosition = getItemPosition(position)
            val screenWidth = width
            val itemWidth = context.resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._50sdp)
            val centerPosition = itemPosition - (screenWidth / 2) + (itemWidth / 2)
            smoothScrollTo(centerPosition, 0)
        }
    }

    private fun getRealPosition(position: Int): Int {

        val availableFlags = getAvailableFlagsCount()
        return ((position - 5 + availableFlags) % availableFlags)
    }

    private fun getAvailableFlagsCount(): Int {

        return try {
            val assetFiles = context.assets.list("flat_natitional") ?: emptyArray()
            assetFiles.count { it.endsWith(".png") }
        } catch (e: Exception) {
            64
        }
    }

    fun setScrolling(scrolling: Boolean) {
        isScrolling = scrolling
        updateFlagAppearance()
    }

    fun setSelectedPosition(position: Int) {
        if (position >= 0 && position < flagViews.size) {
            selectedPosition = position
            updateFlagAppearance()
            val realIndex = getRealPosition(position) + 1
            onFlagSelectedListener?.invoke("flat_$realIndex")
        }
    }

    private fun updateFlagAppearance() {
        flagViews.forEachIndexed { index, flagView ->
            when {
                isScrolling -> {

                    flagView.alpha = 1.0f
                    flagView.scaleX = 1.0f
                    flagView.scaleY = 1.0f
                }
                index == selectedPosition -> {

                    flagView.alpha = 1.0f
                    flagView.scaleX = 1.2f
                    flagView.scaleY = 1.2f
                }
                else -> {

                    flagView.alpha = 0.4f
                    flagView.scaleX = 1.0f
                    flagView.scaleY = 1.0f
                }
            }
        }
    }

    fun startSingleAutoScroll() {
        if (isAutoScrolling) return

        isAutoScrolling = true
        setScrolling(true)

        val randomDuration = Random.nextLong(5000, 7000)

        Handler(Looper.getMainLooper()).postDelayed({
            stopAutoScroll()
        }, randomDuration)

        autoScrollHandler = Handler(Looper.getMainLooper())
        autoScrollRunnable = object : Runnable {
            override fun run() {
                if (isAutoScrolling) {
                    try {
                        val currentScrollX = scrollX
                        val maxScrollX = flagContainer.width - width

                        if (currentScrollX >= maxScrollX - 200) {

                            scrollTo(getItemPosition(5), 0)
                        } else if (currentScrollX <= getItemPosition(5)) {

                            scrollTo(maxScrollX - 200, 0)
                        } else {

                            smoothScrollBy(300, 0)
                        }

                        autoScrollHandler?.postDelayed(this, 50)
                    } catch (e: Exception) {
                        e.printStackTrace()
                        stopAutoScroll()
                    }
                }
            }
        }
        autoScrollHandler?.postDelayed(autoScrollRunnable!!, 50)
    }

    fun stopAutoScroll() {
        isAutoScrolling = false
        setScrolling(false)
        autoScrollRunnable?.let { runnable ->
            autoScrollHandler?.removeCallbacks(runnable)
        }

        updateSelectedPositionFromScroll()
    }

    private fun updateSelectedPositionFromScroll() {
        post {
            val currentScrollX = scrollX
            val itemWidth = context.resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._50sdp)
            val marginHorizontal = context.resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._4sdp)
            val itemTotalWidth = itemWidth + marginHorizontal * 2
            val screenCenter = currentScrollX + width / 2
            val centerPosition = screenCenter / itemTotalWidth

            val newSelectedPosition = centerPosition.coerceIn(0, flagViews.size - 1)
            setSelectedPosition(newSelectedPosition)
            centerOnPosition(newSelectedPosition)
        }
    }

    fun setOnFlagSelectedListener(listener: (String) -> Unit) {
        onFlagSelectedListener = listener
    }

    fun startRecordingScroll() {
        setScrolling(true)

        autoScrollHandler = Handler(Looper.getMainLooper())
        autoScrollRunnable = object : Runnable {
            override fun run() {
                if (isScrolling) {
                    try {
                        val currentScrollX = scrollX
                        val maxScrollX = flagContainer.width - width

                        if (currentScrollX >= maxScrollX - 200) {

                            scrollTo(0, 0)
                        } else {

                            smoothScrollBy(400, 0)
                        }

                        autoScrollHandler?.postDelayed(this, 50)
                    } catch (e: Exception) {
                        e.printStackTrace()
                        setScrolling(false)
                    }
                }
            }
        }
        autoScrollHandler?.postDelayed(autoScrollRunnable!!, 50)
    }

    fun stopRecordingScroll() {
        setScrolling(false)
        autoScrollRunnable?.let { runnable ->
            autoScrollHandler?.removeCallbacks(runnable)
        }
        updateSelectedPositionFromScroll()
    }

    fun cleanup() {
        stopAutoScroll()
        autoScrollHandler = null
        autoScrollRunnable = null
        onFlagSelectedListener = null
    }
}
