package com.jiaobei.app.ui.util

import android.content.Context
import android.media.MediaPlayer
import com.jiaobei.app.R

/** Plays the bundled wooden moon-block clatter through the framework MediaPlayer. */
class CupSoundPlayer(context: Context) {
    private val player: MediaPlayer? = runCatching {
        MediaPlayer.create(context.applicationContext, R.raw.cup_clack)?.apply {
            setVolume(0.9f, 0.9f)
        }
    }.getOrNull()

    fun play() {
        val mediaPlayer = player ?: return
        try {
            if (mediaPlayer.isPlaying) {
                mediaPlayer.pause()
            }
            mediaPlayer.seekTo(0)
            mediaPlayer.start()
        } catch (_: IllegalStateException) {
            // Playback was released or the player is not ready; dropping the cue is safe.
        }
    }

    fun release() {
        try {
            player?.release()
        } catch (_: IllegalStateException) {
            // Already released.
        }
    }
}