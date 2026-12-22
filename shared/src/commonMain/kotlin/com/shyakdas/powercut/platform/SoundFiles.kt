package com.shyakdas.powercut.platform

import com.shyakdas.powercut.core.Effect
import com.shyakdas.powercut.core.Voice
import com.shyakdas.powercut.resources.Res

internal val Effect.fileName: String get() = "${name.lowercase()}.wav"
internal val Voice.fileName: String get() = "${name.lowercase()}.mp3"

internal suspend fun Effect.bytes(): ByteArray = Res.readBytes("files/effects/$fileName")
internal suspend fun Voice.bytes(): ByteArray = Res.readBytes("files/voice/$fileName")
