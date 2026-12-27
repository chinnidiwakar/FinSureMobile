package com.finsure.mobile.core.notifications

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Lightweight periodic background poll using Android's built-in JobScheduler
 * (no Firebase/FCM dependency required for self-hosters).
 */
@AndroidEntryPoint
class ActivityPollJobService : JobService() {

    @Inject lateinit var alertChecker: ActivityAlertChecker

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        activeJob = scope.launch {
            try {
                try {
                    alertChecker.check()
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    // A background check must never crash the app process.
                    android.util.Log.w("ActivityPollJobService", "alert check failed", t)
                }
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        return true
    }

    companion object {
        private const val JOB_ID = 4107
        private const val INTERVAL_MS = 60L * 60L * 1000L // 1 hour

        fun schedule(context: Context) {
            val scheduler = context.getSystemService(JOB_SCHEDULER_SERVICE) as JobScheduler
            val component = ComponentName(context, ActivityPollJobService::class.java)
            val info = JobInfo.Builder(JOB_ID, component)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(INTERVAL_MS)
                .setPersisted(false)
                .build()
            scheduler.schedule(info)
        }
    }
}
