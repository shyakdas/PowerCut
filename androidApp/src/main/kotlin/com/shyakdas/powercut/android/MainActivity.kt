package com.shyakdas.powercut.android

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.shyakdas.powercut.core.Game
import com.shyakdas.powercut.core.ProgressStore
import com.shyakdas.powercut.core.Screen
import com.shyakdas.powercut.platform.AndroidDisk
import com.shyakdas.powercut.platform.AndroidSound
import com.shyakdas.powercut.ui.PowerCutApp
import com.shyakdas.powercut.ui.hasBrightSky
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel

class MainActivity : ComponentActivity() {

    private val scope = MainScope()
    private val night = SystemBarStyle.dark(Color.TRANSPARENT)

    /** Dark status bar icons, for the cream sky when the light is back. */
    private val day = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
    private lateinit var sound: AndroidSound
    private lateinit var game: Game

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(night, night)

        sound = AndroidSound(applicationContext, scope)
        game = Game(
            scope = scope,
            store = ProgressStore(AndroidDisk(applicationContext)),
            sound = sound,
            cloud = FirebaseCloud.create(this),
            ads = AdMobRewardAds.create(this),
        )

        setContent {
            val state by game.state.collectAsState()
            BackHandler(enabled = state.screen != Screen.HOME || state.sheet != null) { game.back() }
            val bright = state.hasBrightSky
            LaunchedEffect(bright) { enableEdgeToEdge(if (bright) day else night, night) }
            PowerCutApp(game)
        }
    }

    override fun onStart() {
        super.onStart()
        game.resume()
    }

    override fun onStop() {
        super.onStop()
        game.quiet()
    }

    override fun onDestroy() {
        scope.cancel()
        sound.release()
        super.onDestroy()
    }
}
