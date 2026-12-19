package com.example.util

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.util.Log

/**
 * Distinct synthesized audio cues for critical marketplace events.
 * Respects the user's notification sound preference toggle.
 */
object SoundEffects {
    private val mainHandler = Handler(Looper.getMainLooper())

    fun play(soundKey: String, enabled: Boolean) {
        if (!enabled) return
        val (tone, durationMs) = when (soundKey.lowercase()) {
            "new_order" -> ToneGenerator.TONE_PROP_BEEP2 to 180
            "order_confirmed" -> ToneGenerator.TONE_PROP_ACK to 220
            "order_rejected" -> ToneGenerator.TONE_PROP_NACK to 260
            "order_progress" -> ToneGenerator.TONE_SUP_PIP to 160
            "order_completed" -> ToneGenerator.TONE_DTMF_9 to 280
            "support_message" -> ToneGenerator.TONE_PROP_BEEP to 140
            else -> ToneGenerator.TONE_PROP_BEEP to 120
        }
        try {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 65)
            tg.startTone(tone, durationMs)
            mainHandler.postDelayed({
                try {
                    tg.release()
                } catch (_: Exception) {
                }
            }, (durationMs + 120).toLong())
        } catch (e: Exception) {
            Log.w("SoundEffects", "Tone unavailable: ${e.message}")
        }
    }
}
