package com.shyakdas.powercut.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

/** Loops one track at a time and fades between them. Everything here runs on the main thread. */
internal class MusicPlayer(context: Context, private val scope: CoroutineScope) {

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()
    private val manager = context.getSystemService(AudioManager::class.java)

    /** A call or another app may take the sound for a while. The music waits, then goes on. */
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attributes)
        .setOnAudioFocusChangeListener { change ->
            when (change) {
                AudioManager.AUDIOFOCUS_GAIN -> player?.start()
                AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> player?.pause()
            }
        }
        .build()

    private var player: MediaPlayer? = null
    private var work: Job? = null
    private var volume = 0f

    /** Someone is speaking, so the music steps back. */
    var quiet = false
        set(value) {
            field = value
            if (work?.isActive != true && player != null) work = scope.launch { fade() }
        }

    /** Fades out what plays now, then loops [file]. Null only stops. */
    fun loop(file: (suspend () -> File?)?) {
        work?.cancel()
        work = scope.launch {
            fade { 0f }
            stop()
            val next = file?.invoke()
            if (next == null) {
                manager?.abandonAudioFocusRequest(focus)
                return@launch
            }
            if (manager?.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return@launch
            player = open(next) ?: return@launch
            fade()
        }
    }

    fun release() {
        work?.cancel()
        stop()
        manager?.abandonAudioFocusRequest(focus)
    }

    private fun open(file: File): MediaPlayer? {
        val fresh = MediaPlayer()
        return try {
            fresh.setAudioAttributes(attributes)
            fresh.setDataSource(file.path)
            fresh.isLooping = true
            fresh.prepare()
            fresh.setVolume(0f, 0f)
            fresh.start()
            fresh
        } catch (_: Exception) {
            // Music that fails must never stop the game.
            fresh.release()
            null
        }
    }

    private fun stop() {
        player?.release()
        player = null
        volume = 0f
    }

    private suspend fun fade(target: () -> Float = { if (quiet) MUSIC_UNDER_VOICE else MUSIC_VOLUME }) {
        val playing = player ?: return
        while (abs(target() - volume) > STEP) {
            volume += if (target() > volume) STEP else -STEP
            playing.setVolume(volume, volume)
            delay(STEP_TIME)
        }
    }

    private companion object {
        const val STEP = 0.02f
        const val STEP_TIME = 25L
    }
}
