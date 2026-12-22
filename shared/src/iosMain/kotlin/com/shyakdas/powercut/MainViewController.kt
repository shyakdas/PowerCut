package com.shyakdas.powercut

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.window.ComposeUIViewController
import com.shyakdas.powercut.core.Game
import com.shyakdas.powercut.core.ProgressStore
import com.shyakdas.powercut.platform.AppleDisk
import com.shyakdas.powercut.platform.AppleSound
import com.shyakdas.powercut.ui.PowerCutApp
import platform.Foundation.NSNotificationCenter
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIApplicationWillEnterForegroundNotification

/** Called from Swift. Online saving and ads are Android only for now, so iOS uses the offline defaults. */
@Suppress("FunctionName", "unused")
fun MainViewController() = ComposeUIViewController {
    val scope = rememberCoroutineScope()
    val game = remember { Game(scope, ProgressStore(AppleDisk()), AppleSound(scope)) }
    DisposableEffect(game) {
        val center = NSNotificationCenter.defaultCenter
        val away = center.addObserverForName(UIApplicationDidEnterBackgroundNotification, null, null) { game.quiet() }
        val back = center.addObserverForName(UIApplicationWillEnterForegroundNotification, null, null) { game.resume() }
        onDispose {
            center.removeObserver(away)
            center.removeObserver(back)
        }
    }
    PowerCutApp(game)
}
