package com.titanbbl.funny.face.filter.game.utils

import android.os.Bundle
import android.util.Log
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.ktx.Firebase

object BBLTrackingHelper {

    private var mFirebaseAnalytics: FirebaseAnalytics = Firebase.analytics

    fun userProperty(name: String, value: String): BBLTrackingHelper {
        Firebase.analytics.setUserProperty(name, value)
        return this
    }

    fun logEvent(eventName: String, params: Bundle?): BBLTrackingHelper {
        Firebase.analytics.logEvent(eventName, params)
        return this
    }

    fun logEventClick(activityName: String, eventName: String, params: Bundle?): BBLTrackingHelper {
        Log.d("BBLTrackingHelper", "logEvent: $activityName click $eventName")
        Firebase.analytics.logEvent("${activityName}_click_$eventName", params)
        return this
    }

    fun addScreenTrack(screenName: String): BBLTrackingHelper {
        Firebase.analytics.logEvent(screenName, null)
        return this
    }

    fun fromScreenToScreen(fromScreen: String, toScreen: String): BBLTrackingHelper {
        Log.d("BBLTrackingHelper", "fromScreenToScreen: $fromScreen to $toScreen")
        Firebase.analytics.logEvent(
            "${fromScreen}_${toScreen}", null
        )
        return this
    }

    object Params {}
}
