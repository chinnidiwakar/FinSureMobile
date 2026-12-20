package com.finsure.mobile

import android.app.Application
import com.finsure.mobile.core.notifications.ActivityPollJobService
import com.finsure.mobile.core.notifications.FinSureNotifier
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class FinSureApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FinSureNotifier.ensureChannels(this)
        ActivityPollJobService.schedule(this)
    }
}
