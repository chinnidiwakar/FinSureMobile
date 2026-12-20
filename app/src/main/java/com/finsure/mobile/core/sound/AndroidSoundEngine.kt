package com.finsure.mobile.core.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.finsure.mobile.R

private const val MIN_COOLDOWN_MS = 65L

class AndroidSoundEngine(
    context: Context,
    override val isEnabled: Boolean,
) : FinSoundEngine {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var lastPlayedAt = 0L
    private var released = false

    private val soundPool: SoundPool? = if (isEnabled) {
        SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
    } else {
        null
    }

    private val ids: Map<String, Int> = soundPool?.let { pool ->
        mapOf(
            "nav" to pool.load(appContext, R.raw.fin_nav_tick, 1),
            "select" to pool.load(appContext, R.raw.fin_select_click, 1),
            "txn" to pool.load(appContext, R.raw.fin_txn_confirm, 1),
            "bill" to pool.load(appContext, R.raw.fin_bill_paid, 1),
            "refresh" to pool.load(appContext, R.raw.fin_refresh_done, 1),
            "error" to pool.load(appContext, R.raw.fin_error, 1),
        )
    } ?: emptyMap()

    private fun play(key: String, volume: Float = 0.55f) {
        if (!isEnabled || released) return
        if (audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastPlayedAt < MIN_COOLDOWN_MS) return
        val soundId = ids[key] ?: return
        lastPlayedAt = now
        soundPool?.play(soundId, volume, volume, 1, 0, 1.0f)
    }

    override fun navTick() = play("nav", 0.35f)
    override fun selectClick() = play("select", 0.4f)
    override fun transactionConfirmed() = play("txn", 0.65f)
    override fun billPaid() = play("bill", 0.6f)
    override fun refreshDone() = play("refresh", 0.4f)
    override fun error() = play("error", 0.5f)

    fun release() {
        released = true
        soundPool?.release()
    }
}

@Composable
fun rememberSoundEngine(enabled: Boolean): FinSoundEngine {
    val context = LocalContext.current
    val engine = remember(context, enabled) {
        if (enabled) AndroidSoundEngine(context, isEnabled = true) else null
    }
    DisposableEffect(engine) {
        onDispose { engine?.release() }
    }
    return engine ?: NoOpSoundEngine
}
