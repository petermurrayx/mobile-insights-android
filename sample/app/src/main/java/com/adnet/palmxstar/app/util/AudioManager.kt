package com.example.palmistryshowcase.util

import android.content.Context
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import com.example.palmistryshowcase.R

/**
 * AudioManager - Singleton object for managing background music playback
 * Matches iOS implementation behavior:
 * - Plays melody.mp3 on loop
 * - Smooth fade-in effect
 * - Handles app lifecycle (pause/resume)
 */
object AudioManager {
    private var mediaPlayer: MediaPlayer? = null
    private var fadeHandler: Handler? = null
    private var fadeRunnable: Runnable? = null
    private val targetVolume = 0.08f
    private var isPrepared = false

    /**
     * Initialize the audio player with the given context
     */
    fun prepare(context: Context) {
        if (isPrepared) return

        try {
            mediaPlayer = MediaPlayer.create(context.applicationContext, R.raw.melody)?.apply {
                isLooping = true
                setVolume(0f, 0f) // Start at zero volume for fade-in
            }
            isPrepared = true
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Start playing the melody with a smooth fade-in effect
     * @param fadeDuration Duration of fade-in effect in milliseconds (default: 1500ms)
     */
    fun play(fadeDuration: Long = 1500) {
        mediaPlayer?.let { player ->
            if (!player.isPlaying) {
                player.start()
            }

            // Cancel any existing fade
            fadeRunnable?.let { fadeHandler?.removeCallbacks(it) }

            // Fade in
            fadeHandler = Handler(Looper.getMainLooper())
            val steps = 30
            val stepTime = fadeDuration / steps
            val volumeIncrement = targetVolume / steps

            var currentStep = 0
            fadeRunnable = object : Runnable {
                override fun run() {
                    if (currentStep < steps) {
                        val newVolume = volumeIncrement * currentStep
                        player.setVolume(newVolume, newVolume)
                        currentStep++
                        fadeHandler?.postDelayed(this, stepTime)
                    } else {
                        player.setVolume(targetVolume, targetVolume)
                    }
                }
            }
            fadeHandler?.post(fadeRunnable!!)
        }
    }

    /**
     * Pause the melody with a smooth fade-out effect
     * @param fadeDuration Duration of fade-out effect in milliseconds (default: 1000ms)
     */
    fun pause(fadeDuration: Long = 1000) {
        mediaPlayer?.let { player ->
            if (!player.isPlaying) return

            // Cancel any existing fade
            fadeRunnable?.let { fadeHandler?.removeCallbacks(it) }

            // Fade out
            fadeHandler = Handler(Looper.getMainLooper())
            val steps = 20
            val stepTime = fadeDuration / steps
            val currentVolume = targetVolume
            val volumeDecrement = currentVolume / steps

            var currentStep = 0
            fadeRunnable = object : Runnable {
                override fun run() {
                    if (currentStep < steps) {
                        val newVolume = currentVolume - (volumeDecrement * currentStep)
                        player.setVolume(newVolume, newVolume)
                        currentStep++
                        fadeHandler?.postDelayed(this, stepTime)
                    } else {
                        player.setVolume(0f, 0f)
                        player.pause()
                    }
                }
            }
            fadeHandler?.post(fadeRunnable!!)
        }
    }

    /**
     * Stop and release the media player
     */
    fun stop() {
        fadeRunnable?.let { fadeHandler?.removeCallbacks(it) }
        mediaPlayer?.apply {
            if (isPlaying) stop()
            release()
        }
        mediaPlayer = null
        isPrepared = false
    }

    /**
     * Resume playback (used when app comes to foreground)
     */
    fun resume() {
        if (isPrepared) {
            play()
        }
    }

    /**
     * Check if the player is currently playing
     */
    fun isPlaying(): Boolean = mediaPlayer?.isPlaying ?: false
}
