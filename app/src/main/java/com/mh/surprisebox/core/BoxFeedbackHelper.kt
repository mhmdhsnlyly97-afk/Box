package com.mh.surprisebox.core

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

object BoxFeedbackHelper {
    private val audioScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var activeSoundJob: Job? = null

    fun canPlaySound(context: Context): Boolean {
        return runCatching {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (audioManager != null) {
                if (audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) return false
                if (audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) == 0) return false
            }
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            if (notificationManager != null) {
                val filter = notificationManager.currentInterruptionFilter
                if (filter == NotificationManager.INTERRUPTION_FILTER_NONE ||
                    filter == NotificationManager.INTERRUPTION_FILTER_ALARMS
                ) {
                    return false
                }
            }
            true
        }.getOrDefault(false)
    }

    fun triggerBoxHaptic(view: View, isCompletion: Boolean) {
        runCatching {
            val constant = if (isCompletion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.CONTEXT_CLICK
            }
            view.performHapticFeedback(constant)
        }
    }

    fun playSoftChime(context: Context) {
        val appContext = context.applicationContext
        if (!canPlaySound(appContext)) return

        activeSoundJob?.cancel()
        activeSoundJob = audioScope.launch {
            var track: AudioTrack? = null
            try {
                val sampleRate = 22050
                val durationMs = 150
                val sampleCount = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(sampleCount)

                for (i in 0 until sampleCount) {
                    val t = i.toDouble() / sampleRate
                    val progress = i.toDouble() / sampleCount
                    val freq = if (progress < 0.45) 587.33 else 880.0
                    val fadeIn = if (progress < 0.1) progress / 0.1 else 1.0
                    val fadeOut = (1.0 - progress)
                    pcm[i] = (sin(2.0 * PI * freq * t) * fadeIn * fadeOut * 3600.0).toInt().toShort()
                }

                val bufferBytes = pcm.size * 2
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                delay(durationMs.toLong() + 40L)
            } catch (_: Throwable) {
                // Ignore audio hardware/environment limitations safely
            } finally {
                runCatching { track?.stop() }
                runCatching { track?.release() }
            }
        }
    }
}
