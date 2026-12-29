package com.finsure.mobile.core.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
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
 * Listens for incoming bank SMS when the user enables live SMS forwarding in Settings.
 * Reassembles multi-part messages per sender, strips OTP/password content on-device,
 * and forwards matching messages to the user's configured FinOS server via [SmsIngestRepository].
 */
@AndroidEntryPoint
class SmsReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "SmsReceiver"
    }

    @Inject lateinit var prefs: SessionPreferences
    @Inject lateinit var credentialStore: SecureCredentialStore
    @Inject lateinit var repository: SmsIngestRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return

        val pendingResult = goAsync()
        scope.launch {
            try {
                if (!prefs.isAutoForwardSmsFlow.first()) return@launch
                val token = credentialStore.loadSmsToken() ?: run {
                    credentialStore.clearSmsToken()
                    prefs.setAutoForwardSms(false)
                    Log.w(TAG, "No cached SMS ingest key; open Settings to re-enable auto-forward")
                    return@launch
                }
                val patterns = credentialStore.loadSmsSenderPatterns()
                    ?: SmsIngestClient.FALLBACK_PATTERNS

                messages
                    .filter { it.originatingAddress != null }
                    .groupBy { it.originatingAddress!! }
                    .forEach { (sender, parts) ->
                        val senderLower = sender.lowercase()
                        if (patterns.none { senderLower.contains(it) }) return@forEach

                        val body = parts.joinToString(separator = "") { it.messageBody ?: "" }
                        if (body.isBlank()) return@forEach
                        val bodyLower = body.lowercase()
                        if (SmsIngestClient.SECRET_WORDS.any { bodyLower.contains(it) }) {
                            Log.d(TAG, "Skipping sensitive SMS from $sender")
                            return@forEach
                        }

                        val timestampMillis = parts.first().timestampMillis
                        val result = withTimeoutOrNull(4_500L) {
                            repository.ingest(token, sender, body, timestampMillis)
                        }
                        if (result == null) {
                            reportRetrySchedulingFailure(
                                SmsForwardJobService.enqueue(context, sender, body, timestampMillis),
                            ) { Log.e(TAG, it) }
                        } else result.fold(
                            onSuccess = { outcome ->
                                when (outcome) {
                                    SmsIngestOutcome.ACCEPTED -> {
                                        Log.d(TAG, "Forwarded incoming SMS (${parts.size} part(s))")
                                    }
                                    SmsIngestOutcome.RETRYABLE -> {
                                        Log.w(TAG, "Server reported retryable error; queueing SMS from $sender")
                                        reportRetrySchedulingFailure(
                                            SmsForwardJobService.enqueue(context, sender, body, timestampMillis),
                                        ) { Log.e(TAG, it) }
                                    }
                                    SmsIngestOutcome.NON_RETRYABLE -> {
                                        // Visible in SMS Activity so the user can fix accounts & retry manually.
                                        Log.w(TAG, "FinOS skipped SMS from $sender (non-retryable outcome)")
                                    }
                                    SmsIngestOutcome.UNKNOWN -> {
                                        Log.w(TAG, "Unrecognised FinOS ingest status for SMS from $sender")
                                    }
                                }
                            },
                            onFailure = { err ->
                                when {
                                    isAuthFailure(err) -> {
                                        Log.w(TAG, "401 on live SMS forward — clearing stale SMS key")
                                        credentialStore.clearSmsToken()
                                        prefs.setAutoForwardSms(false)
                                    }
                                    isTransientFailure(err) -> {
                                        reportRetrySchedulingFailure(
                                            SmsForwardJobService.enqueue(context, sender, body, timestampMillis),
                                        ) { Log.e(TAG, it) }
                                    }
                                    else -> {
                                        Log.w(TAG, "Failed forwarding SMS: ${err.message}")
                                    }
                                }
                            },
                        )
                    }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
