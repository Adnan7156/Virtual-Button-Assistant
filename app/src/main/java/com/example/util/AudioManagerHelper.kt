package com.example.util

import android.content.Context
import android.media.AudioManager
import android.os.Build
import com.example.data.AudioStreamType

/**
 * Helper class to programmatically trigger system volume events via Android AudioManager.
 */
class AudioManagerHelper(private val context: Context) {
    private val audioManager: AudioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    /**
     * Programmatically raises the volume for the specified stream type or active stream.
     * Uses AudioManager.ADJUST_RAISE with system UI and audio feedback flags.
     */
    fun increaseVolume(
        streamType: AudioStreamType = AudioStreamType.MEDIA,
        showUi: Boolean = true,
        playSound: Boolean = true
    ) {
        adjustVolumeInternal(
            direction = AudioManager.ADJUST_RAISE,
            streamType = streamType,
            showUi = showUi,
            playSound = playSound
        )
    }

    /**
     * Programmatically lowers the volume for the specified stream type or active stream.
     * Uses AudioManager.ADJUST_LOWER with system UI and audio feedback flags.
     */
    fun decreaseVolume(
        streamType: AudioStreamType = AudioStreamType.MEDIA,
        showUi: Boolean = true,
        playSound: Boolean = true
    ) {
        adjustVolumeInternal(
            direction = AudioManager.ADJUST_LOWER,
            streamType = streamType,
            showUi = showUi,
            playSound = playSound
        )
    }

    /**
     * Internal volume adjuster handling flags and API compatibility fallbacks.
     */
    private fun adjustVolumeInternal(
        direction: Int,
        streamType: AudioStreamType,
        showUi: Boolean,
        playSound: Boolean
    ) {
        var flags = 0
        if (showUi) {
            flags = flags or AudioManager.FLAG_SHOW_UI
        }
        if (playSound) {
            flags = flags or AudioManager.FLAG_PLAY_SOUND
        }
        flags = flags or AudioManager.FLAG_VIBRATE

        try {
            // First attempt: direct stream volume adjustment
            audioManager.adjustStreamVolume(
                streamType.streamInt,
                direction,
                flags
            )
        } catch (_: Exception) {
            try {
                // Second attempt: suggested stream volume adjustment (respects active playback)
                audioManager.adjustSuggestedStreamVolume(
                    direction,
                    streamType.streamInt,
                    flags
                )
            } catch (_: Exception) {
                try {
                    // Third attempt: generic global volume adjustment
                    audioManager.adjustVolume(direction, flags)
                } catch (_: Exception) {}
            }
        }
    }

    /**
     * Toggles mute on the specified audio stream.
     */
    fun toggleMute(streamType: AudioStreamType) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                audioManager.adjustStreamVolume(
                    streamType.streamInt,
                    AudioManager.ADJUST_TOGGLE_MUTE,
                    AudioManager.FLAG_SHOW_UI or AudioManager.FLAG_PLAY_SOUND
                )
            } else {
                val current = audioManager.getStreamVolume(streamType.streamInt)
                if (current > 0) {
                    audioManager.setStreamVolume(streamType.streamInt, 0, AudioManager.FLAG_SHOW_UI)
                } else {
                    val max = audioManager.getStreamMaxVolume(streamType.streamInt)
                    audioManager.setStreamVolume(streamType.streamInt, (max / 2).coerceAtLeast(1), AudioManager.FLAG_SHOW_UI)
                }
            }
        } catch (_: Exception) {}
    }

    /**
     * Returns current volume and maximum volume for the stream type.
     */
    fun getVolumeLevel(streamType: AudioStreamType): Pair<Int, Int> {
        return try {
            val cur = audioManager.getStreamVolume(streamType.streamInt)
            val max = audioManager.getStreamMaxVolume(streamType.streamInt)
            Pair(cur, max)
        } catch (_: Exception) {
            Pair(5, 15)
        }
    }

    /**
     * Cycles through phone ringer modes: Normal -> Vibrate -> Silent -> Normal
     */
    fun cycleRingerMode(): Int {
        val current = audioManager.ringerMode
        val next = when (current) {
            AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
            AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        try {
            audioManager.ringerMode = next
        } catch (_: Exception) {}
        return next
    }
}

