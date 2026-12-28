package com.finsure.mobile.core.sms

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.os.PersistableBundle
import android.util.Log
import com.finsure.mobile.core.network.ApiError
import com.finsure.mobile.core.network.ApiException
import com.finsure.mobile.core.network.SecureCredentialStore
import com.finsure.mobile.data.repository.SmsIngestRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

internal fun allocateRetryJobId(baseId: Int, maxSlots: Int, pendingIds: Set<Int>): Int? =
    (baseId until baseId + maxSlots).firstOrNull { it !in pendingIds }

internal fun reportRetrySchedulingFailure(scheduled: Boolean, logError: (String) -> Unit) {
    if (!scheduled) logError("SMS retry could not be queued")
}

/**
 * Retries forwarding a single bank SMS using Android's built-in JobScheduler
 * with exponential backoff whenever the device is offline or the server returns 5xx.
 */
@AndroidEntryPoint
class SmsForwardJobService : JobService() {

    @Inject lateinit var credentialStore: SecureCredentialStore
    @Inject lateinit var repository: SmsIngestRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        val extras = params?.extras ?: return false
        val sender = extras.getString(KEY_SENDER) ?: return false
        val body = extras.getString(KEY_BODY) ?: return false
        val timestampMillis = extras.getLong(KEY_TIMESTAMP, 0L)
        if (timestampMillis <= 0L) return false

        activeJob = scope.launch {
            var shouldReschedule = false
            try {
                val token = credentialStore.loadSmsToken()
                if (token == null) {
                    Log.w(TAG, "No cached SMS key; aborting queued retry for $sender")
                    return@launch
                }
                repository.ingest(token, sender, body, timestampMillis).fold(
                    onSuccess = {
                        Log.d(TAG, "Retry forwarded SMS from $sender")
                    },
                    onFailure = { err ->
                        val apiErr = (err as? ApiException)?.error
                        when {
                            apiErr == ApiError.Unauthorized ||
                                (apiErr is ApiError.Http && apiErr.code == 401) -> {
                                Log.w(TAG, "401 on queued SMS retry — clearing stale key")
                                credentialStore.clearSmsToken()
                            }
                            apiErr is ApiError.Network ||
                                (apiErr is ApiError.Http && apiErr.code >= 500) -> {
                                Log.w(TAG, "Transient failure retrying SMS from $sender — rescheduling")
                                shouldReschedule = true
                            }
                            else -> {
                                Log.w(TAG, "Permanent failure retrying SMS from $sender: ${err.message}")
                            }
                        }
                    },
                )
            } finally {
                jobFinished(params, shouldReschedule)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        return true
    }

    companion object {
        private const val TAG = "SmsForwardJobService"
        private const val KEY_SENDER = "sender"
        private const val KEY_BODY = "body"
        private const val KEY_TIMESTAMP = "timestamp"
        private const val BASE_JOB_ID = 5200
        private const val MAX_SLOTS = 99

        @Synchronized
        fun enqueue(context: Context, sender: String, body: String, timestampMillis: Long): Boolean {
            val scheduler = context.getSystemService(JOB_SCHEDULER_SERVICE) as JobScheduler
            val pendingIds = scheduler.allPendingJobs.mapTo(mutableSetOf()) { it.id }
            val jobId = allocateRetryJobId(BASE_JOB_ID, MAX_SLOTS, pendingIds) ?: run {
                Log.e(TAG, "SMS retry queue is full; unable to schedule another retry")
                return false
            }
            val component = ComponentName(context, SmsForwardJobService::class.java)
            val extras = PersistableBundle().apply {
                putString(KEY_SENDER, sender)
                putString(KEY_BODY, body)
                putLong(KEY_TIMESTAMP, timestampMillis)
            }
            val info = JobInfo.Builder(jobId, component)
                .setExtras(extras)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setBackoffCriteria(30_000L, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
                .setPersisted(false)
                .build()
            val result = scheduler.schedule(info)
            if (result != JobScheduler.RESULT_SUCCESS) Log.e(TAG, "Android rejected SMS retry job ($result)")
            return result == JobScheduler.RESULT_SUCCESS
        }
    }
}
