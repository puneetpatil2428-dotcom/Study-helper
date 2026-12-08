package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import android.util.Log
import com.example.notifications.StudySyncNotificationHelper

class StudySyncApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        StudySyncNotificationHelper.createNotificationChannels(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            Log.d("StudySyncMemory", "System requested memory trim (level=$level)")
        }
    }
}
