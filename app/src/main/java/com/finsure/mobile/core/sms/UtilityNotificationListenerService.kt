package com.finsure.mobile.core.sms

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.finsure.mobile.core.network.ApiError
import com.finsure.mobile.core.network.ApiException
import com.finsure.mobile.core.network.SecureCredentialStore
import com.finsure.mobile.core.network.SessionPreferences
import com.finsure.mobile.data.repository.SmsIngestRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/**
 * Forwards APEPDCL "Eastern Power" bill notifications to FinOS's existing SMS
 * ingest endpoint when the user enables auto-forward and grants notification
 * access. Only notifications matching [UtilityBillNotification]'s strict text
 * guard are sent; everything else stays on device.
 */
@AndroidEntryPoint
class UtilityNotificationListenerService : NotificationListenerService() {

    companion object {
        private const val TAG = "UtilityNotificationListener"
        private const val MAX_SEEN_SIGNATURES = 32
    }

    @Inject lateinit var prefs: SessionPreferences
    @Inject lateinit var credentialStore: SecureCredentialStore
    @Inject lateinit var repository: SmsIngestRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val seenSignatures = LinkedHashSet<String>()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val body = listOf(title, text, bigText)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString("\n")
        if (!UtilityBillNotification.isUtilityBillNotification(body)) return

        val timestampMillis = when {
            sbn.postTime > 0L -> sbn.postTime
            notification.`when` > 0L -> notification.`when`
            else -> System.currentTimeMillis()
        }
        val signature = "${sbn.key}:$timestampMillis:${body.hashCode()}"
        synchronized(seenSignatures) {
            if (!seenSignatures.add(signature)) return
            if (seenSignatures.size > MAX_SEEN_SIGNATURES) {
                seenSignatures.remove(seenSignatures.first())
            }
        }

        scope.launch {
            try {
                if (!prefs.isAutoForwardSmsFlow.first()) return@launch
                val token = credentialStore.loadSmsToken() ?: run {
                    Log.w(TAG, "No cached SMS ingest key; open Settings to re-enable auto-forward")
                    return@launch
                }
                val result = withTimeoutOrNull(4_500L) {
                    repository.ingest(
                        token,
                        UtilityBillNotification.SENDER,
                        body,
                        timestampMillis,
                    )
                }
                if (result == null) {
                    reportRetrySchedulingFailure(
                        SmsForwardJobService.enqueue(
                            applicationContext,
                            UtilityBillNotification.SENDER,
                            body,
                            timestampMillis,
                        ),
                    ) { Log.e(TAG, it) }
                } else result.fold(
                    onSuccess = {
                        Log.d(TAG, "Forwarded utility bill notification")
                    },
                    onFailure = { err ->
                        val apiErr = (err as? ApiException)?.error
                        when {
                            apiErr == ApiError.Unauthorized ||
                                (apiErr is ApiError.Http && apiErr.code == 401) -> {
                                Log.w(TAG, "401 on utility notification forward — clearing stale SMS key")
                                credentialStore.clearSmsToken()
                            }
                            apiErr is ApiError.Network ||
                                (apiErr is ApiError.Http && apiErr.code >= 500) -> {
                                reportRetrySchedulingFailure(
                                    SmsForwardJobService.enqueue(
                                        applicationContext,
                                        UtilityBillNotification.SENDER,
                                        body,
                                        timestampMillis,
                                    ),
                                ) { Log.e(TAG, it) }
                            }
                            else -> {
                                Log.w(TAG, "Failed forwarding utility notification: ${err.message}")
                            }
                        }
                    },
                )
            } catch (e: Exception) {
                Log.w(TAG, "Utility notification handling failed: ${e.message}")
            }
        }
    }
}
