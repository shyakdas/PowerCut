package com.shyakdas.powercut.platform

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import com.shyakdas.powercut.core.Effect

/** Short, soft vibrations. Phones without a motor simply stay still. */
internal class Buzzer(context: Context) {

    private val motor: Vibrator? = context.getSystemService(Vibrator::class.java)?.takeIf { it.hasVibrator() }

    fun buzz(effect: Effect) {
        motor?.vibrate(
            when (effect) {
                Effect.ON, Effect.OFF, Effect.TICK -> once(12)
                Effect.NO -> VibrationEffect.createWaveform(longArrayOf(0, 20, 60, 20), -1)
                Effect.CUT -> once(40)
                Effect.UPSET -> once(60)
                Effect.LIGHT -> once(80)
            },
        )
    }

    private fun once(ms: Long) = VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)
}
