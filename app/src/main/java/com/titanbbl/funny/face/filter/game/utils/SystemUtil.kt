package com.titanbbl.funny.face.filter.game.utils

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Bitmap
import android.os.Build
import android.util.Log
import android.widget.ImageView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.load.model.GlideUrl
import com.bumptech.glide.load.model.LazyHeaders
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.RequestOptions
import com.facebook.shimmer.Shimmer
import com.facebook.shimmer.ShimmerDrawable
import java.util.*

object SystemUtil {
    private var myLocale: Locale? = null

    fun setLocale(context: Context) {
        val language = getPreLanguage(context)
        if (language == "") {
            val config = Configuration()
            val locale = Locale.getDefault()
            Locale.setDefault(locale)
            config.locale = locale
            context.resources.updateConfiguration(config, context.resources.displayMetrics)
        } else {
            changeLang(language, context)
        }
    }

    private fun changeLang(lang: String?, context: Context) {
        if (lang.equals("", ignoreCase = true)) return
        myLocale = Locale(lang)
        saveLocale(context, lang)
        Locale.setDefault(myLocale)
        val config = Configuration()
        config.locale = myLocale
        context.resources.updateConfiguration(config, context.resources.displayMetrics)
    }

    private fun saveLocale(context: Context, lang: String?) {
        setPreLanguage(context, lang)
    }

    @SuppressLint("ObsoleteSdkInt")
    fun getPreLanguage(mContext: Context): String? {
        val preferences = mContext.getSharedPreferences("MY_PRE", Context.MODE_PRIVATE)
        Locale.getDefault().displayLanguage
        val lang: String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            Resources.getSystem().configuration.locales[0].language
        } else {
            Resources.getSystem().configuration.locale.language
        }
        return if (!languageApp.contains(lang)) {
            preferences.getString("KEY_LANGUAGE", "en")
        } else {
            preferences.getString("KEY_LANGUAGE", lang)
        }
    }

    fun setPreLanguage(context: Context, language: String?) {
        if (language == null || language == "") {
            return
        } else {
            val preferences = context.getSharedPreferences("MY_PRE", Context.MODE_PRIVATE)
            preferences.edit().putString("KEY_LANGUAGE", language).apply()
        }
    }

    val languageApp: List<String>
        get() {
            val languages: MutableList<String> = ArrayList()

            languages.add("cs")
            languages.add("de")
            languages.add("en")
            languages.add("es")
            languages.add("fil")
            languages.add("fr")
            languages.add("hi")
            languages.add("hr")
            languages.add("in")
            languages.add("it")
            languages.add("ko")
            languages.add("ja")
            languages.add("ms")
            languages.add("nl")
            languages.add("pl")
            languages.add("pt")
            languages.add("ru")
            languages.add("sr")
            languages.add("sv")
            languages.add("tr")
            languages.add("vi")
            languages.add("zh")
            return languages
        }

    fun ImageView.loadImageWithHeader(
        context: Context,
        url: String,
        requestOptions: RequestOptions = RequestOptions(),
        onResourceReady: (Bitmap) -> Unit = {},
        onLoadFailed: (Exception?) -> Unit = {}
    ) {
        val shimmer = Shimmer.AlphaHighlightBuilder()
            .setDuration(1800)
            .setBaseAlpha(0.7f)
            .setHighlightAlpha(0.6f)
            .setDirection(Shimmer.Direction.LEFT_TO_RIGHT)
            .setAutoStart(true)
            .build()

        val shimmerDrawable = ShimmerDrawable().apply {
            setShimmer(shimmer)
        }

        val glideUrl = GlideUrl(
            url, LazyHeaders.Builder().addHeader("accessKey","03d01bc4-2cec-4d16-92ca5d0d2ca5-3eae-4cb8").build()
        )

        Glide.with(context).asBitmap()
            .load(glideUrl).placeholder(shimmerDrawable).diskCacheStrategy(DiskCacheStrategy.ALL)
            .apply(requestOptions).listener(object : RequestListener<Bitmap> {
                override fun onLoadFailed(
                    e: GlideException?,
                    model: Any?,
                    target: com.bumptech.glide.request.target.Target<Bitmap?>?,
                    isFirstResource: Boolean
                ): Boolean {
                    onLoadFailed(e)
                    Log.d("TAG", "onLoadFailed: " + e)
                    return false
                }

                override fun onResourceReady(
                    resource: Bitmap?,
                    model: Any?,
                    target: com.bumptech.glide.request.target.Target<Bitmap?>?,
                    dataSource: DataSource?,
                    isFirstResource: Boolean
                ): Boolean {
                    this@loadImageWithHeader.setImageBitmap(resource)
                    resource?.let {
                        onResourceReady(it)
                    }
                    return true
                }
            }).into(this)
    }
}
