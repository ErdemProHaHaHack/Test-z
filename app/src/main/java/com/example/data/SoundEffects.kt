package com.example.data

import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Lightweight zero-asset game-show sound effects powered by Android's ToneGenerator.
 * Fails silently on devices without audio output or when muted.
 */
object SoundEffects {
    private const val TAG = "SoundEffects"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun playTone(tone: Int, durationMs: Int, volume: Int = 75) {
        scope.launch {
            var generator: ToneGenerator? = null
            try {
                generator = ToneGenerator(AudioManager.STREAM_MUSIC, volume)
                generator.startTone(tone, durationMs)
                delay(durationMs.toLong() + 40L)
            } catch (e: Exception) {
                Log.w(TAG, "Tone playback skipped: ${e.message}")
            } finally {
                try {
                    generator?.release()
                } catch (_: Exception) {
                    // Ignore release failures on restricted audio stacks
                }
            }
        }
    }

    fun playCorrect(enabled: Boolean) {
        if (!enabled) return
        playTone(ToneGenerator.TONE_PROP_ACK, 150, 80)
    }

    fun playWrong(enabled: Boolean) {
        if (!enabled) return
        playTone(ToneGenerator.TONE_PROP_NACK, 260, 80)
    }

    fun playTick(enabled: Boolean) {
        if (!enabled) return
        playTone(ToneGenerator.TONE_PROP_BEEP, 60, 45)
    }

    fun playJoker(enabled: Boolean) {
        if (!enabled) return
        playTone(ToneGenerator.TONE_PROP_BEEP2, 120, 65)
    }

    fun playVictory(enabled: Boolean) {
        if (!enabled) return
        playTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 320, 80)
    }

    fun playWheelWinner(enabled: Boolean) {
        if (!enabled) return
        playTone(ToneGenerator.TONE_SUP_CONFIRM, 220, 80)
    }
}
