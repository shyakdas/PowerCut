package com.shyakdas.powercut.platform

import com.shyakdas.powercut.core.Effect
import com.shyakdas.powercut.core.Sound
import com.shyakdas.powercut.core.Voice
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import platform.AVFAudio.AVAudioPlayer
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class AppleSound(scope: CoroutineScope) : Sound {

    private val effects = mutableMapOf<Effect, AVAudioPlayer>()
    private val light = UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleLight)
    private val heavy = UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleHeavy)
    private val notice = UINotificationFeedbackGenerator()

    init {
        scope.launch {
            for (effect in Effect.entries) effects[effect] = player(effect.bytes())
        }
    }

    override fun play(effect: Effect) {
        val player = effects[effect] ?: return
        player.currentTime = 0.0
        player.play()
    }

    override fun buzz(effect: Effect) = when (effect) {
        Effect.ON, Effect.OFF, Effect.TICK -> light.impactOccurred()
        Effect.CUT -> heavy.impactOccurred()
        Effect.NO, Effect.UPSET -> notice.notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeError)
        Effect.LIGHT -> notice.notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
    }

    override suspend fun speak(voice: Voice): Boolean {
        val player = player(voice.bytes())
        if (!player.play()) return false
        try {
            delay((player.duration * 1000).toLong())
        } finally {
            player.stop()
        }
        return true
    }

    private fun player(bytes: ByteArray): AVAudioPlayer {
        val data = bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
        return AVAudioPlayer(data = data, error = null).apply { prepareToPlay() }
    }
}
