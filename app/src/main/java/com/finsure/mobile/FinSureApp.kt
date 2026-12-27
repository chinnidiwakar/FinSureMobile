package com.finsure.mobile

import android.app.Application
import android.os.Build
import com.finsure.mobile.core.notifications.ActivityPollJobService
import com.finsure.mobile.core.notifications.FinSureNotifier
import dagger.hilt.android.HiltAndroidApp
import java.io.File

@HiltAndroidApp
class FinSureApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FinSureNotifier.ensureChannels(this)
        ActivityPollJobService.schedule(this)
        installCrashLogWriter()
    }

    /**
     * Appends uncaught-exception stacks to a readable file (no permissions needed)
     * so a crash on a device without adb can still be diagnosed.
     * Path: Android/data/com.finsure.mobile/files/crash.log
     */
    private fun installCrashLogWriter() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val dir = getExternalFilesDir(null) ?: filesDir
                val file = File(dir, "crash.log")
                val entry = buildString {
                    append("=== ").append(java.util.Date()).append(" ===\n")
                    append("device=").append(Build.MANUFACTURER).append(' ').append(Build.MODEL)
                    append(" android=").append(Build.VERSION.RELEASE)
                    append(" sdk=").append(Build.VERSION.SDK_INT).append('\n')
                    append(android.util.Log.getStackTraceString(throwable)).append("\n\n")
                }
                file.appendText(entry)
            }
            previous?.uncaughtException(thread, throwable)
        }
    }
}
