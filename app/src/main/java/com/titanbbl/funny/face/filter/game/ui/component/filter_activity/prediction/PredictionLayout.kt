package com.titanbbl.funny.face.filter.game.ui.component.filter_activity.prediction

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.databinding.DataBindingUtil
import com.titanbbl.funny.face.filter.game.R
import com.titanbbl.funny.face.filter.game.databinding.LayoutPredictionBinding
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions

class PredictionLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val binding: LayoutPredictionBinding

    init {
        binding = DataBindingUtil.inflate(
            LayoutInflater.from(context),
            R.layout.layout_prediction,
            this,
            true
        )

        attrs?.let { parseAttributes(it) }
    }

    private fun parseAttributes(attrs: AttributeSet) {
        val typedArray = context.obtainStyledAttributes(attrs, R.styleable.PredictionLayout)
        try {

            val text = typedArray.getString(R.styleable.PredictionLayout_predictionText)
            text?.let { setText(it) }

            val imageRes = typedArray.getResourceId(R.styleable.PredictionLayout_predictionImage, 0)
            if (imageRes != 0) {
                setImageResource(imageRes)
            }

            val imageUrl = typedArray.getString(R.styleable.PredictionLayout_predictionImageUrl)
            imageUrl?.let { setImageUrl(it) }

            val textSize = typedArray.getDimension(R.styleable.PredictionLayout_predictionTextSize, 20f)
            setTextSize(textSize)

            val textColor = typedArray.getColor(R.styleable.PredictionLayout_predictionTextColor, 0)
            if (textColor != 0) {
                setTextColor(textColor)
            }

            val backgroundColor = typedArray.getColor(R.styleable.PredictionLayout_predictionBackgroundColor, 0)
            if (backgroundColor != 0) {
                setBackgroundColor(backgroundColor)
            }

            val cornerRadius = typedArray.getDimension(R.styleable.PredictionLayout_predictionCornerRadius, 0f)
            if (cornerRadius > 0f) {
                setCornerRadius(cornerRadius)
            }

        } finally {
            typedArray.recycle()
        }
    }

    fun setText(text: String) {
        binding.tvContent.text = text
    }

    fun setTextWithAnimation(text: String) {
        binding.tvContent.alpha = 0f
        binding.tvContent.text = text
        binding.tvContent.animate()
            .alpha(1f)
            .setDuration(300)
            .start()
    }

    fun setBackgroundDrawable(drawableRes: Int) {
        binding.imgBackground.setBackgroundResource(drawableRes)
    }

    fun setImageResource(resourceId: Int) {
        Glide.with(context)
            .load(resourceId)
            .transition(DrawableTransitionOptions.withCrossFade())
            .into(binding.imgBackground)
    }

    fun setImageUrl(url: String) {
        Glide.with(context)
            .load(url)
            .transition(DrawableTransitionOptions.withCrossFade())
            .into(binding.imgBackground)
    }

    fun setImage(image: Any) {
        Glide.with(context)
            .load(image)
            .transition(DrawableTransitionOptions.withCrossFade())
            .into(binding.imgBackground)
    }

    fun setTextSize(size: Float) {
        binding.
        tvContent.textSize = size
    }

    fun setQuestion(text: String){
        binding.tvQuestion.text = text
    }

    fun setTextColor(color: Int) {
        binding.tvContent.setTextColor(color)
    }

    fun setBackgroundColorCode(color: Int) {
        binding.imgBackground.setBackgroundColor(color)
    }

    fun setCornerRadius(radius: Float) {
        binding.imgBackground.clipToOutline = true
        binding.imgBackground.outlineProvider = object : android.view.ViewOutlineProvider() {
            override fun getOutline(view: android.view.View, outline: android.graphics.Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, radius)
            }
        }
    }

    fun getText(): String {
        return binding.tvContent.text.toString()
    }

    fun clearImage() {
        binding.imgBackground.setImageDrawable(null)
    }
}
