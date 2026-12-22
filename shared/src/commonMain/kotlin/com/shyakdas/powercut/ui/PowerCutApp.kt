package com.shyakdas.powercut.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.shyakdas.powercut.core.Game
import com.shyakdas.powercut.core.GameState
import com.shyakdas.powercut.core.Lesson
import com.shyakdas.powercut.core.Screen
import com.shyakdas.powercut.core.Sheet
import com.shyakdas.powercut.core.Verdict

private val DesignWidth = 390.dp
private val DesignHeight = 760.dp

@Composable
fun PowerCutApp(game: Game) {
    val state by game.state.collectAsState()
    Box(Modifier.fillMaxSize().background(Colors.Night)) {
        BoxWithConstraints(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center,
        ) {
            // The house has a fixed shape, so the whole design grows or shrinks to fit any screen.
            val fit = minOf(maxWidth / DesignWidth, maxHeight / DesignHeight)
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density * fit, fontScale = 1f)) {
                Box(Modifier.width(DesignWidth).fillMaxHeight()) {
                    Showing(state, game)
                    state.notice?.let { Notice(it) }
                }
            }
        }
        Curtain(state.shown)
    }
}

/** Each new screen comes up out of the dark, like a light that was just switched on. It never takes a touch. */
@Composable
private fun Curtain(shown: Shown) {
    val clock = rememberClock(shown)
    Box(Modifier.fillMaxSize().drawBehind { drawRect(Colors.Night, alpha = (1f - clock.longValue / 340f).coerceIn(0f, 1f)) })
}

@Composable
private fun BoxScope.Notice(text: String) = Box(
    Modifier.align(Alignment.TopCenter).padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().rise(distance = -24f, length = 300f)
        .background(Colors.Chalk, RoundedCornerShape(16.dp)).padding(horizontal = 20.dp, vertical = 14.dp),
) {
    Label(text, 17, 24, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, FontWeight.SemiBold, Colors.Night)
}

private enum class Shown { HOME, STORY, MAP, CHAPTER, BRIEF, PLAY, WIN, LOSE, HINT, PAUSE, SAVE, SOON }

private val GameState.shown: Shown
    get() = when {
        sheet == Sheet.HINT -> Shown.HINT
        sheet == Sheet.PAUSE -> Shown.PAUSE
        sheet == Sheet.SAVE -> Shown.SAVE
        sheet == Sheet.SOON -> Shown.SOON
        screen == Screen.HOME -> Shown.HOME
        screen == Screen.STORY || screen == Screen.LESSON -> Shown.STORY
        screen == Screen.MAP -> Shown.MAP
        screen == Screen.CHAPTER -> Shown.CHAPTER
        screen == Screen.BRIEF -> Shown.BRIEF
        verdict is Verdict.Won -> Shown.WIN
        verdict != null -> Shown.LOSE
        else -> Shown.PLAY
    }

/** The light is back, so the sky is cream and the status bar needs dark icons. */
val GameState.hasBrightSky: Boolean
    get() = shown == Shown.WIN || (shown == Shown.STORY && screen == Screen.LESSON && lesson == Lesson.DONE)

@Composable
private fun Showing(state: GameState, game: Game) {
    when (state.shown) {
        Shown.HOME -> HomeScreen(state, game)
        Shown.STORY -> StoryScreen(state, game)
        Shown.MAP -> MapScreen(state, game)
        Shown.CHAPTER -> ChapterScreen(state, game)
        Shown.BRIEF -> BriefScreen(state, game)
        Shown.PLAY -> PlayScreen(state, game)
        Shown.WIN -> WinScreen(state, game)
        Shown.LOSE -> LoseScreen(state, game)
        Shown.HINT -> HintScreen(state, game)
        Shown.PAUSE -> PauseScreen(state, game)
        Shown.SAVE -> SaveScreen(state, game)
        Shown.SOON -> SoonScreen(state, game)
    }
}
