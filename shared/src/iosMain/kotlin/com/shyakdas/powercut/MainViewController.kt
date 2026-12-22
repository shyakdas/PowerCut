package com.shyakdas.powercut

import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.window.ComposeUIViewController
import com.shyakdas.powercut.core.Game
import com.shyakdas.powercut.core.ProgressStore
import com.shyakdas.powercut.platform.AppleDisk
import com.shyakdas.powercut.platform.AppleSound
import com.shyakdas.powercut.ui.PowerCutApp

/** Called from Swift. Online saving and ads are Android only for now, so iOS uses the offline defaults. */
@Suppress("FunctionName", "unused")
fun MainViewController() = ComposeUIViewController {
    val scope = rememberCoroutineScope()
    val game = remember { Game(scope, ProgressStore(AppleDisk()), AppleSound(scope)) }
    PowerCutApp(game)
}
