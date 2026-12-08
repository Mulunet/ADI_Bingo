package com.example.util

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.util.Log
import com.example.data.local.AppPreferences
import java.util.Locale

/**
 * Provides synthesized sound effects (via ToneGenerator), Android TextToSpeech ball caller audio,
 * and tactile haptic feedback without needing external audio asset files, gated by AppPreferences toggles.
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

    @Volatile
    private var ttsReady: Boolean = false

    private val ttsLazy: Lazy<TextToSpeech?> = lazy {
        try {
            var instance: TextToSpeech? = null
            instance = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    try {
                        instance?.language = Locale.US
                        instance?.setSpeechRate(1.06f)
                        ttsReady = true
                    } catch (e: Exception) {
                        Log.w(TAG, "TTS configuration failed", e)
                    }
                }
            }
            instance
        } catch (e: Exception) {
            Log.w(TAG, "TextToSpeech unavailable", e)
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

    fun speakBall(columnLetter: String, number: Int) {
        if (!preferences.soundEnabled.value) return
        val engine = try {
            ttsLazy.value
        } catch (e: Exception) {
            null
        } ?: return
        if (!ttsReady) return
        try {
            engine.speak(
                "$columnLetter $number",
                TextToSpeech.QUEUE_FLUSH,
                null,
                "ball_${columnLetter}_$number"
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to speak ball $columnLetter $number", e)
        }
    }

    fun speakBingo() {
        if (!preferences.soundEnabled.value) return
        val engine = try {
            ttsLazy.value
        } catch (e: Exception) {
            null
        } ?: return
        if (!ttsReady) return
        try {
            engine.speak(
                "Bingo!",
                TextToSpeech.QUEUE_FLUSH,
                null,
                "bingo_winner"
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to speak Bingo!", e)
        }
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
        speakBingo()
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
        try {
            if (ttsLazy.isInitialized()) {
                ttsLazy.value?.stop()
                ttsLazy.value?.shutdown()
            }
        } catch (_: Exception) {
        }
    }

    private companion object {
        const val TAG = "FeedbackManager"
    }
}
