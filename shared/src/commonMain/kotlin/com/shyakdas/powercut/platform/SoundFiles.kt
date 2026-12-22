package com.shyakdas.powercut.platform

import com.shyakdas.powercut.core.Effect
import com.shyakdas.powercut.core.Track
import com.shyakdas.powercut.core.Voice
import com.shyakdas.powercut.resources.Res

internal val Effect.fileName: String get() = "${name.lowercase()}.wav"
internal val Voice.fileName: String get() = "${name.lowercase()}.mp3"

internal val Track.fileName: String get() = "${name.lowercase()}.mp3"

internal suspend fun Effect.bytes(): ByteArray = Res.readBytes("files/effects/$fileName")
internal suspend fun Voice.bytes(): ByteArray = Res.readBytes("files/voice/$fileName")
internal suspend fun Track.bytes(): ByteArray = Res.readBytes("files/music/$fileName")

/** The music stays behind everything else, and steps back when someone speaks. */
internal const val MUSIC_VOLUME = 0.32f
internal const val MUSIC_UNDER_VOICE = 0.1f
