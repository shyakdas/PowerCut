package com.shyakdas.powercut.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shyakdas.powercut.core.Game
import com.shyakdas.powercut.core.GameState
import com.shyakdas.powercut.core.Person
import com.shyakdas.powercut.core.Verdict
import com.shyakdas.powercut.core.Words
import com.shyakdas.powercut.core.clock

@Composable
fun WinScreen(state: GameState, game: Game) {
    val won = state.verdict as? Verdict.Won ?: return
    val level = state.level
    val beat = Words.beats[level.number - 1].after
    val windows = windowsFor(level.rooms.map { it.person })
    Box(Modifier.fillMaxSize()) {
        City(Power.BACK, { if (won.rating == 1) Mood.OK else Mood.HAPPY }, Modifier.fillMaxSize().padding(bottom = 236.dp), windows = windows)
        Confetti(Modifier.fillMaxSize())
        InTheHouse(236.dp) {
            val said by rememberSteps(1700)
            if (said > 0) Bubble(windowOf(beat.first, windows), beat.second)
        }
        Column(
            Modifier.fillMaxWidth().padding(top = 12.dp).rise(delay = 500),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Label("Light aa gayi!", 48, 48, weight = FontWeight.Bold, color = Colors.Night)
            Label(if (won.rating == 1) "Almost everyone is happy" else "The whole house is happy", 18, 28, color = Colors.Night)
        }
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(236.dp).floodDown(Colors.Night).padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Row(
                    Modifier.semantics(mergeDescendants = true) { contentDescription = "${won.rating} of 3 bulbs" },
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (bulb in 1..3) {
                        val lit = bulb <= won.rating
                        Bulb(lit, 52.dp, if (lit) Modifier.pop(delay = 1020L + bulb * 180, length = 500f) else Modifier)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Label("${won.batteryLeft} of ${level.battery}", 24, 32, weight = FontWeight.Bold)
                    Label("Battery saved", 14, 20, color = Colors.Soft)
                }
            }
            val upset = won.upset
            Label(
                when {
                    upset != null -> "${upset.sad}. Keep everyone happy for the second bulb."
                    won.rating == 3 -> "A perfect evening, on the least battery possible."
                    else -> "Save ${level.battery - level.best - won.batteryLeft} more battery to earn the third bulb."
                },
                16,
                24,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton("Play again", game::playAgain, Modifier.weight(1f), Looks.Quiet)
                TextButton(if (state.isLastLevel) "What comes next" else "Next level", game::nextLevel, Modifier.weight(1.4f))
            }
        }
    }
}

@Composable
fun LoseScreen(state: GameState, game: Game) {
    val verdict = state.verdict ?: return
    val reasons = when (verdict) {
        is Verdict.InverterDied -> listOf(
            "The battery ran out at ${clock(verdict.turn)}",
            "Light was due back at ${clock(state.level.turns)}",
        )
        is Verdict.Angry -> verdict.upset.take(3).map { it.sad }
        is Verdict.Won -> emptyList()
    }
    Box(Modifier.fillMaxSize()) {
        City(Power.CUT, { Mood.SAD }, Modifier.fillMaxSize().padding(bottom = 396.dp), zoom = 0.84f, windows = windowsFor(state.level.rooms.map { it.person }))
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(396.dp).floodDown(Colors.Night).padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 8.dp).rise(delay = 300),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val title = if (verdict is Verdict.InverterDied) "The inverter died" else "The house is angry"
                Label(title, 36, 40, Modifier.padding(bottom = 4.dp), FontWeight.Bold)
                for (reason in reasons) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Cross(20.dp, Colors.CoralText)
                        Label(reason, 18, 28)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AdButton(state, "Watch an ad, go back 20 minutes", "Go back 20 minutes", Looks.Main, game::rewind)
                TextButton("Start again for free", game::playAgain, Modifier.fillMaxWidth(), Looks.Quiet, enabled = !state.busy)
                PlainButton("Back to levels", game::openMap, Modifier.fillMaxWidth(), Colors.Lamp)
            }
        }
    }
}

/** Says plainly when an ad comes first. With no ads in this build, the same thing is free. */
@Composable
private fun AdButton(state: GameState, withAd: String, free: String, look: ButtonLook, onClick: () -> Unit) = ChunkyButton(
    onClick,
    Modifier.fillMaxWidth(),
    look,
    enabled = !state.busy,
) {
    if (state.hasAds) {
        AdIcon(22.dp, look.text)
        Spacer(Modifier.width(8.dp))
    }
    val word = if (state.busy) "Opening the ad" else if (state.hasAds) withAd else free
    Label(word, 18, 26, weight = FontWeight.Bold, color = look.text, maxLines = 1)
}

@Composable
fun HintScreen(state: GameState, game: Game) {
    val move = state.move
    Column(
        Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton("Close hint", game::closeSheet) { Cross(22.dp) }
        Column(Modifier.rise()) {
            Face(Person.DADI, Mood.HAPPY, 148.dp)
            Label("Dadi says", 36, 40, Modifier.padding(top = 24.dp), FontWeight.Bold)
            Label(move ?: state.level.hint, 24, 32, Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite })
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (move == null) {
                Label("This hint is free. The next one shows the exact move for this turn.", 16, 24, Modifier.padding(bottom = 8.dp), color = Colors.Soft)
                AdButton(state, "Watch an ad, show my move", "Show my move", Looks.Quiet, game::showMove)
            } else if (move != Words.TOO_LATE) {
                Label("This is the best move for this turn.", 16, 24, Modifier.padding(bottom = 8.dp), color = Colors.Soft)
            }
            TextButton("Got it, keep playing", game::closeSheet, Modifier.fillMaxWidth(), enabled = !state.busy)
        }
    }
}
