package com.titanbbl.funny.face.filter.game.ui.component.filter_activity.prediction

import android.widget.FrameLayout
import androidx.fragment.app.FragmentActivity

fun PredictionLayout.setContent(text: String, image: Any) {
    setText(text)
    setImage(image)
}

fun PredictionLayout.setContentWithUrl(text: String, imageUrl: String) {
    setText(text)
    setImageUrl(imageUrl)
}

fun PredictionLayout.setContentWithResource(text: String, imageResource: Int) {
    setText(text)
    setImageResource(imageResource)
}

fun FragmentActivity.findPredictionLayout(id: Int): PredictionLayout? {
    return findViewById(id)
}

fun FrameLayout.findPredictionLayout(id: Int): PredictionLayout? {
    return findViewById(id)
}
