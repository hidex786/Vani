package com.example.tts

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.WindowManager
import kotlin.math.roundToInt

object WritingAssistHelper {
    private var toneGenerator: ToneGenerator? = null

    init {
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
        } catch (_: Exception) {
            // ToneGenerator not available on some headless environments
        }
    }

    /**
     * Plays a soft alert chime/tone to inform the physical writer that the next chunk is coming up.
     */
    fun playReadyAlert() {
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
        } catch (_: Exception) {
            // Safe fallback
        }
    }

    /**
     * Plays a subtle completion ding when passage is finished.
     */
    fun playCompletionTone() {
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_PROMPT, 250)
        } catch (_: Exception) {
            // Safe fallback
        }
    }

    /**
     * Calculates the estimated physical handwriting speed in Words Per Minute (WPM)
     * based on chunk word count, speech duration, and pause duration.
     */
    fun calculateEstimatedWpm(chunkSize: Int, pauseSeconds: Float, speechRate: Float): Int {
        // Average speaking time per word is ~0.45s at 1.0x rate
        val speakingTimePerChunk = (chunkSize * 0.45f) / speechRate.coerceAtLeast(0.5f)
        val totalCycleSeconds = speakingTimePerChunk + pauseSeconds
        if (totalCycleSeconds <= 0f) return 0
        val cyclesPerMinute = 60f / totalCycleSeconds
        val wpm = (cyclesPerMinute * chunkSize).roundToInt()
        return wpm.coerceIn(5, 180)
    }

    /**
     * Toggles screen keep-awake flag so user's phone does not sleep while writing in notebook.
     */
    fun setKeepScreenOn(activity: Activity?, keepOn: Boolean) {
        activity?.let {
            if (keepOn) {
                it.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                it.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }
}
