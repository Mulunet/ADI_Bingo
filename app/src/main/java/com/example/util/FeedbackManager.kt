package com.example.util

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.example.data.local.AppPreferences

/**
 * Provides synthesized sound effects (via ToneGenerator) and tactile haptic feedback
 * without needing external audio asset files, gated by AppPreferences toggles.
 */
class FeedbackManager(
    context: Context,
    private val preferences: AppPreferences
) {
    private val appContext = context.applicationContext

    private val toneGeneratorLazy = lazy {
        try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 65)
        } catch (e: Exception) {
            Log.w(TAG, "ToneGenerator unavailable", e)
            null
        }
    }

    private val vibrator: Vibrator? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (e: Exception) {
            Log.w(TAG, "Vibrator unavailable", e)
            null
        }
    }

    fun playCountdownTick() {
        playTone(ToneGenerator.TONE_PROP_BEEP, 70)
        vibrate(20L, 60)
    }

    fun playBallDrawn() {
        playTone(ToneGenerator.TONE_PROP_ACK, 85)
    }

    fun playValidDaub() {
        playTone(ToneGenerator.TONE_PROP_BEEP2, 110)
        vibrate(32L, 120)
    }

    fun playMarkTentative() {
        playTone(ToneGenerator.TONE_SUP_PIP, 50)
        vibrate(14L, 45)
    }

    fun playBingoFanfare() {
        playTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 360)
        vibrate(160L, 220)
    }

    private fun playTone(toneType: Int, durationMs: Int) {
        if (!preferences.soundEnabled.value) return
        try {
            toneGeneratorLazy.value?.startTone(toneType, durationMs)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to play tone $toneType", e)
        }
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        if (!preferences.hapticsEnabled.value) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            val effect = VibrationEffect.createOneShot(
                durationMs,
                amplitude.coerceIn(1, 255)
            )
            vib.vibrate(effect)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to vibrate", e)
        }
    }

    fun release() {
        try {
            if (toneGeneratorLazy.isInitialized()) {
                toneGeneratorLazy.value?.release()
            }
        } catch (_: Exception) {
        }
    }

    private companion object {
        const val TAG = "FeedbackManager"
    }
}
