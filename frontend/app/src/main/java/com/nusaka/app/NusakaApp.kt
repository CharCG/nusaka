package com.nusaka.app

import android.app.Application
import com.nusaka.app.worker.StreakReminderWorker
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class NusakaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        StreakReminderWorker.createChannel(this)
    }
}
