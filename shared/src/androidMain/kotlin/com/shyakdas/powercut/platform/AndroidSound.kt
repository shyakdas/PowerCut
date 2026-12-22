package com.shyakdas.powercut.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import com.shyakdas.powercut.core.Effect
import com.shyakdas.powercut.core.Sound
import com.shyakdas.powercut.core.Track
import com.shyakdas.powercut.core.Voice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

class AndroidSound(context: Context, scope: CoroutineScope) : Sound {

    private val folder = File(context.cacheDir, "sound").apply { mkdirs() }
    private val gameAudio = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val pool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(gameAudio).build()
    private val effects = ConcurrentHashMap<Effect, Int>()
    private val buzzer = Buzzer(context)
    private val music = MusicPlayer(context, scope)

    init {
        scope.launch(Dispatchers.IO) {
            for (effect in Effect.entries) {
                orNull { effects[effect] = pool.load(copy(effect.fileName, effect.bytes()).path, 1) }
            }
        }
    }

    override fun play(effect: Effect) {
        effects[effect]?.let { pool.play(it, 1f, 1f, 1, 0, 1f) }
    }

    override fun buzz(effect: Effect) = buzzer.buzz(effect)

    override suspend fun speak(voice: Voice): Boolean {
        val file = withContext(Dispatchers.IO) { orNull { copy(voice.fileName, voice.bytes()) } } ?: return false
        val player = MediaPlayer()
        try {
            player.setAudioAttributes(gameAudio)
            orNull {
                player.setDataSource(file.path)
                player.prepare()
            } ?: return false
            return suspendCancellableCoroutine { waiting ->
                player.setOnCompletionListener { if (waiting.isActive) waiting.resume(true) }
                player.setOnErrorListener { _, _, _ ->
                    if (waiting.isActive) waiting.resume(false)
                    true
                }
                music.quiet = true
                player.start()
            }
        } finally {
            music.quiet = false
            player.release()
        }
    }

    override fun music(track: Track?) =
        if (track == null) music.loop(null) else music.loop { withContext(Dispatchers.IO) { orNull { copy(track.fileName, track.bytes()) } } }

    /** Call when the screen is gone for good. */
    fun release() {
        music.release()
        pool.release()
    }

    /** The Android players need a real file, so each sound is copied out of the app once per launch. */
    private fun copy(name: String, bytes: ByteArray): File = File(folder, name).apply { writeBytes(bytes) }

    /** A sound that fails must never stop the game. */
    private inline fun <T : Any> orNull(block: () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}
