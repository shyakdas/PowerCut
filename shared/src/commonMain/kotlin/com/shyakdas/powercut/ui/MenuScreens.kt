package com.shyakdas.powercut.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shyakdas.powercut.core.Game
import com.shyakdas.powercut.core.GameState
import com.shyakdas.powercut.core.Levels
import com.shyakdas.powercut.core.Rules
import com.shyakdas.powercut.core.Screen
import com.shyakdas.powercut.core.clock

@Composable
fun HomeScreen(state: GameState, game: Game) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Label("Power", 72, 64, weight = FontWeight.Bold)
                    Label("Cut", 72, 64, weight = FontWeight.Bold, color = Colors.Lamp)
                }
                IconButton("Sound and settings", game::openPause) { SettingsIcon(24.dp) }
            }
            Label("One inverter. Five people.\nKeep them happy till the light is back.", 18, 26, Modifier.padding(top = 8.dp))
        }
        Column {
            House(Power.OUT, Mood.OK)
            Column(
                Modifier.fillMaxWidth().floodDown(Colors.Night).padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton("Play", game::openPlay, Modifier.fillMaxWidth(), size = 22)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.canSignIn) {
                        TextButton("Save progress", game::openSave, Modifier.weight(1f), Looks.Quiet, 48.dp, 16)
                    } else {
                        TextButton("Hear the story", game::openStory, Modifier.weight(1f), Looks.Quiet, 48.dp, 16)
                    }
                    TextButton("Send love", game::openSoon, Modifier.weight(1f), Looks.Quiet, 48.dp, 16)
                }
            }
        }
    }
}

/** The street, played from the bottom up. Each level won lights more of the wire. */
@Composable
fun MapScreen(state: GameState, game: Game) {
    val progress = state.progress
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val bottom = maxHeight.value - 142f
        val step = (bottom - 210f) / (Levels.count - 1)
        val stops = List(Levels.count) { Offset(if (it % 2 == 0) 110f else 280f, bottom - it * step) }
        Canvas(Modifier.fillMaxSize()) {
            at(0f, 0f, size.width, 390f) {
                for (x in listOf(22f, 368f)) {
                    drawLine(Colors.Stone, Offset(x, bottom + 56), Offset(x, 204f), 6f, StrokeCap.Round)
                    drawLine(Colors.Stone, Offset(x - 16, 222f), Offset(x + 16, 222f), 6f, StrokeCap.Round)
                }
                drawPath(wire(stops), Colors.Stone, style = Stroke(4f, cap = StrokeCap.Round))
                drawPath(wire(stops.take(progress.next)), Colors.Lamp, style = Stroke(4f, cap = StrokeCap.Round))
            }
        }
        stops.forEachIndexed { i, stop -> LevelStop(i + 1, state, game, Modifier.offset((stop.x - 44).dp, (stop.y - 28).dp)) }
        Column(
            Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    BackButton(game::openHome)
                    Column(Modifier.weight(1f)) {
                        Label("Your street", 24, 28, weight = FontWeight.Bold)
                        if (progress.signedIn) {
                            Label("Saved with Play Games", 16, 24, weight = FontWeight.SemiBold, color = Colors.Lamp)
                        } else if (state.canSignIn) {
                            Box(Modifier.clickable(role = Role.Button, onClick = game::openSave)) {
                                Label("Save my progress", 16, 24, weight = FontWeight.SemiBold, color = Colors.Lamp)
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Bulb(true, 28.dp)
                        Label("${progress.total} of ${Levels.count * 3}", 18, 28, weight = FontWeight.SemiBold)
                    }
                }
                Row(
                    Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(24.dp)).background(Colors.Card)
                        .clickable(role = Role.Button, onClick = game::openSoon).padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Label("Level ${Levels.count + 1} and up", 20, 26, weight = FontWeight.Bold)
                        Label(if (progress.loveSent) "Coming soon. Love sent" else "Coming soon. Send love", 16, 24, color = Colors.Soft)
                    }
                    Heart(34.dp, filled = progress.loveSent)
                }
            }
            if (progress.next > Levels.count) {
                TextButton("What comes next", game::openSoon, Modifier.fillMaxWidth())
            } else {
                TextButton("Play level ${progress.next}", { game.open(progress.next) }, Modifier.fillMaxWidth())
            }
        }
    }
}

private fun wire(stops: List<Offset>) = Path().apply {
    stops.forEachIndexed { i, stop ->
        if (i == 0) moveTo(stop.x, stop.y) else quadraticTo(195f, (stops[i - 1].y + stop.y) / 2 + 18, stop.x, stop.y)
    }
}

@Composable
private fun LevelStop(level: Int, state: GameState, game: Game, modifier: Modifier) {
    val rating = state.progress.best[level]
    val next = level == state.progress.next
    val open = state.progress.isOpen(level)
    val shape = RoundedCornerShape(16.dp)
    val spoken = "Level $level" + if (rating != null) ", $rating of 3 bulbs" else if (next) ", next" else ", locked"
    Column(modifier.width(88.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Box(
            Modifier
                .size(56.dp)
                .beat(next)
                .background(if (next) Colors.Lamp else if (rating != null) Colors.Stone else Color(0xFF1F1F1F), shape)
                .border(3.dp, if (open) Colors.Lamp else Colors.Dust, shape)
                .clickable(enabled = open, role = Role.Button) { game.open(level) }
                .semantics(mergeDescendants = true) { contentDescription = spoken },
            contentAlignment = Alignment.Center,
        ) {
            Label("$level", 20, 28, weight = FontWeight.Bold, color = if (next) Colors.Night else if (open) Colors.Chalk else Color(0xFFB5B5B0))
        }
        if (rating != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { for (bulb in 1..3) Bulb(bulb <= rating, 18.dp) }
        }
    }
}

/** Who wants what, before the level starts. */
@Composable
fun BriefScreen(state: GameState, game: Game) {
    val level = state.level
    Column(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 12.dp)) {
        BackButton(game::openMap)
        Label("Level ${level.number}", 16, 24, Modifier.padding(top = 12.dp), color = Colors.Soft)
        Label(level.title, 36, 40, weight = FontWeight.Bold)
        Label(level.tip, 18, 28, Modifier.padding(top = 8.dp))
        Column(Modifier.fillMaxWidth().weight(1f).padding(vertical = 12.dp), verticalArrangement = Arrangement.SpaceEvenly) {
            level.rooms.forEachIndexed { i, room ->
                Row(
                    Modifier.fillMaxWidth().rise(delay = i * 80L),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Face(room.person, Mood.OK, 60.dp)
                    Column(Modifier.weight(1f)) {
                        Label(room.want, 18, 26, weight = FontWeight.SemiBold)
                        Label(Rules.needText(level, room), 16, 24, color = Colors.Soft)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Bolt(18.dp, Colors.Lamp)
                        Label("${room.cost}", 20, 28, weight = FontWeight.Bold, color = Colors.Lamp)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Label("Run up to ${level.limit} at once", 16, 24)
            Label("Battery holds ${level.battery}", 16, 24)
        }
        TextButton("Start, light back at ${clock(level.turns)}", game::start, Modifier.fillMaxWidth())
    }
}

@Composable
fun PauseScreen(state: GameState, game: Game) {
    val progress = state.progress
    val playing = state.screen == Screen.PLAY
    Column(
        Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Label(if (playing) "Paused" else "Settings", 36, 40, Modifier.padding(top = 12.dp, bottom = 16.dp), FontWeight.Bold)
            SwitchRow("Sound", !progress.muted, game::toggleSound)
            SwitchRow("Vibration", !progress.still, game::toggleVibration)
            if (progress.signedIn) {
                LinkRow("Save with Play Games", "Saved", game::openSave)
            } else if (state.canSignIn) {
                LinkRow("Save with Play Games", "Sign in", game::openSave)
            }
            LinkRow("How to play", "Watch story", game::openStory)
            if (playing) LinkRow("Leave this level", "All levels", game::openMap)
        }
        TextButton(if (playing) "Keep playing" else "Done", game::closeSheet, Modifier.fillMaxWidth())
    }
}

@Composable
private fun SwitchRow(name: String, on: Boolean, flip: () -> Unit) {
    val knob by animateDpAsState(if (on) 28.dp else 4.dp, tween(300))
    Row(
        Modifier.fillMaxWidth().height(60.dp).clickable(role = Role.Switch, onClick = flip)
            .semantics(mergeDescendants = true) { contentDescription = "$name, " + if (on) "on" else "off" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Label(name, 18, 28, Modifier.weight(1f))
        Label(if (on) "On" else "Off", 16, 24, color = Colors.Soft)
        Box(Modifier.size(56.dp, 32.dp).background(if (on) Colors.Lamp else Colors.Stone, CircleShape)) {
            Box(Modifier.offset(knob, 4.dp).size(24.dp).background(if (on) Colors.Night else Colors.Soft, CircleShape))
        }
    }
}

@Composable
private fun LinkRow(name: String, action: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(60.dp).clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Label(name, 18, 28, Modifier.weight(1f))
        Label(action, 18, 28, weight = FontWeight.SemiBold, color = Colors.Lamp)
    }
}

@Composable
fun SaveScreen(state: GameState, game: Game) {
    val saved = state.progress.signedIn
    Column(
        Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 64.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            repeat(3) { Bulb(true, 104.dp, Modifier.pop(delay = 130L * it, length = 500f)) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Label(if (saved) "Your levels are safe" else "Don’t lose your bulbs", 48, 48, weight = FontWeight.Bold)
            Label(
                if (saved) {
                    "New phone? Sign in with Play Games there, and every level comes back."
                } else {
                    "Sign in with Google Play Games. Your levels come back even if you change your phone."
                },
                20,
                28,
            )
            if (state.signInFailed) {
                Label("That did not work. Check your internet and try again.", 16, 24, weight = FontWeight.SemiBold, color = Colors.CoralText)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (saved) {
                TextButton("Keep playing", game::closeSheet, Modifier.fillMaxWidth())
            } else {
                Label("You can always play without signing in.", 16, 24, Modifier.padding(bottom = 8.dp), color = Colors.Soft)
                TextButton(
                    if (state.busy) "Signing in" else "Sign in with Play Games",
                    game::signIn,
                    Modifier.fillMaxWidth(),
                    if (state.busy) Looks.Waiting else Looks.Main,
                    enabled = !state.busy,
                )
                TextButton("Not now", game::closeSheet, Modifier.fillMaxWidth(), Looks.Quiet, enabled = !state.busy)
            }
        }
    }
}

@Composable
fun SoonScreen(state: GameState, game: Game) {
    val sent = state.progress.loveSent
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            House(Power.EVENING, Mood.HAPPY, scale = 0.86f)
            Column(
                Modifier.fillMaxWidth().weight(1f).padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Label("More levels are\ncoming soon", 36, 40, weight = FontWeight.Bold)
                    Label(
                        when {
                            state.progress.loveDelivered -> "Thank you! Your love reached us, and it helps us make the next chapter."
                            sent -> "Thank you! We will get your love as soon as your phone is online."
                            else -> "Next is Wedding week, with guests, a mixer and not enough power. Do you like the game?"
                        },
                        18,
                        28,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val look = if (sent) Looks.Quiet else Looks.Love
                    ChunkyButton(game::sendLove, Modifier.fillMaxWidth(), look, 72.dp, enabled = !sent) {
                        Heart(32.dp, color = if (sent) Colors.Coral else Colors.Night)
                        Spacer(Modifier.width(12.dp))
                        Label(if (sent) "Love sent" else "Send love", 24, 32, weight = FontWeight.Bold, color = look.text)
                    }
                    TextButton("Back", game::closeSheet, Modifier.fillMaxWidth(), Looks.Quiet)
                }
            }
        }
        if (sent) {
            listOf(30, 88, 150, 206, 262, 320).forEachIndexed { i, x ->
                val clock = rememberClock()
                Heart(
                    32.dp,
                    Modifier.align(Alignment.BottomStart).offset(x.dp, (-150).dp).graphicsLayer {
                        val p = ((clock.longValue - i * 130 % 500) / 1800f).coerceIn(0f, 1f)
                        alpha = keyframes(p, 0f to 0f, 0.2f to 1f, 1f to 0f)
                        translationY = -320f * density * p
                        scaleX = 0.6f + 0.6f * p
                        scaleY = scaleX
                    },
                )
            }
        }
    }
}
