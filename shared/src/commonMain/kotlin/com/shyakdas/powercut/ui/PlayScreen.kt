package com.shyakdas.powercut.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shyakdas.powercut.core.Evening
import com.shyakdas.powercut.core.Game
import com.shyakdas.powercut.core.GameState
import com.shyakdas.powercut.core.Need
import com.shyakdas.powercut.core.Room
import com.shyakdas.powercut.core.Rules
import com.shyakdas.powercut.core.clock

private val Glide = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
fun PlayScreen(state: GameState, game: Game) {
    val evening = state.evening
    val level = state.level
    City(Power.CUT, { Mood.OK }, Modifier.fillMaxSize(), zoom = 0.8f, home = false)
    Column(
        Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconButton("Pause", game::openPause, 44.dp) { PauseIcon(18.dp) }
            Column(Modifier.weight(1f)) {
                Label(level.title, 20, 24, weight = FontWeight.Bold, maxLines = 1)
                Label("Level ${level.number}", 14, 18, color = Colors.Soft)
            }
            Column(horizontalAlignment = Alignment.End) {
                Label(clock(evening.turn), 20, 24, Modifier.pop(evening.turn), FontWeight.Bold, color = Colors.Lamp)
                Label("Light back at ${clock(level.turns)}", 14, 18, color = Colors.Soft)
            }
        }
        Timeline(evening)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LoadMeter(state, Modifier.weight(1f))
            BatteryMeter(evening, Modifier.weight(1f))
        }
        Home(evening, game)
        Label(
            state.message,
            16,
            20,
            Modifier.fillMaxWidth().height(40.dp).semantics { liveRegion = LiveRegionMode.Polite },
            color = if (state.warning) Colors.CoralText else Colors.Chalk,
            align = TextAlign.Center,
            maxLines = 2,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChunkyButton(game::undo, Modifier.width(56.dp), Looks.Quiet, description = "Undo last turn") { UndoIcon(24.dp) }
            ChunkyButton(game::openHint, Modifier.width(56.dp), Looks.Quiet, description = "Get a hint") { IdeaIcon(24.dp) }
            TextButton("Wait 10 minutes", game::waitTenMinutes, Modifier.weight(1f), size = 20)
        }
    }
}

/** One box for each 10 minutes. */
@Composable
private fun Timeline(evening: Evening) {
    val shape = RoundedCornerShape(7.dp)
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (turn in 0 until evening.level.turns) {
            val past = turn < evening.turn
            val now = turn == evening.turn
            Box(
                Modifier.weight(1f).height(26.dp)
                    .background(if (now) Colors.Lamp else if (past) Colors.Stone else Color.Transparent, shape)
                    .border(2.dp, if (now) Colors.Lamp else Colors.Stone, shape),
                contentAlignment = Alignment.Center,
            ) {
                Label(clock(turn), 14, 20, weight = FontWeight.SemiBold, color = if (now) Colors.Night else if (past) Colors.Chalk else Colors.Soft)
            }
        }
    }
}

@Composable
private fun MeterText(name: String, value: String, color: Color = Colors.Chalk) =
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Label(name, 14, 20)
        Label(value, 14, 20, weight = FontWeight.SemiBold, color = color)
    }

@Composable
private fun LoadMeter(state: GameState, modifier: Modifier) {
    val limit = state.level.limit
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        MeterText("Load now", "${state.evening.load} of $limit", if (state.warning) Colors.CoralText else Colors.Chalk)
        Row(Modifier.shake(state.trips), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (step in 0 until limit) {
                val color by animateColorAsState(if (step < state.evening.load) Colors.Lamp else Colors.Slate, tween(300, easing = Glide))
                Box(Modifier.weight(1f).height(14.dp).background(color, RoundedCornerShape(4.dp)))
            }
        }
    }
}

@Composable
private fun BatteryMeter(evening: Evening, modifier: Modifier) {
    val full = evening.level.battery
    val part by animateFloatAsState(evening.batteryLeft / full.toFloat(), tween(500, easing = Glide))
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        MeterText("Battery", "${evening.batteryLeft} of $full")
        Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(4.dp)).background(Colors.Slate)) {
            Box(Modifier.fillMaxWidth(part).fillMaxHeight().background(Colors.Lamp))
        }
    }
}

/** The house cut open. Every room is a button. */
@Composable
private fun Home(evening: Evening, game: Game) {
    val rooms = evening.level.rooms
    // An odd room gets the whole top floor. Two rooms get a floor each.
    val floors = when {
        rooms.size <= 2 -> rooms.map { listOf(it) }
        rooms.size % 2 == 1 -> listOf(rooms.take(1)) + rooms.drop(1).chunked(2)
        else -> rooms.chunked(2)
    }
    val tall = floors.size <= 2
    Column {
        Roof()
        Column(
            Modifier.fillMaxWidth().background(Colors.Stone, RoundedCornerShape(10.dp)).padding(start = 5.dp, end = 5.dp, bottom = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            for (floor in floors) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (room in floor) {
                        val art = if (!tall) 54.dp else if (floor.size == 1) 100.dp else 64.dp
                        RoomButton(room, evening, art, Modifier.weight(1f).height(if (tall) 206.dp else 136.dp)) { game.tapRoom(room) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Roof() = Canvas(Modifier.fillMaxWidth().height(40.dp)) {
    at(0f, 0f, size.width, 358f) {
        drawCircle(Colors.Cream, 9f, Offset(306f, 13f))
        drawCircle(Colors.Night, 8f, Offset(310f, 10f))
        fill("M49 4H93C96 4 98 6 98 9V27C98 30 96 32 93 32H49C46 32 44 30 44 27V9C44 6 46 4 49 4Z", Color(0xFF0B0818))
        line("M46 12h50M46 20h50", Colors.Slate, 2f)
        line("M52 33v2M90 33v2", Colors.Stone, 4f)
        line("M210 34V8M198 10h24M202 17h16", Colors.Ash, 2.5f)
        fill("M0 34H358V41H0Z", Colors.Stone)
    }
}

@Composable
private fun RoomButton(room: Room, evening: Evening, art: Dp, modifier: Modifier, onClick: () -> Unit) {
    val level = evening.level
    val on = room in evening.on
    val upset = Rules.isUpset(level, room, evening.history)
    val done = Rules.isDone(level, room, evening.history)
    val face = if (upset) Mood.SAD else if (on || done) Mood.HAPPY else Mood.OK
    val back by animateColorAsState(if (on) Colors.Lamp else Colors.Card, tween(300, easing = Glide))
    val ink = if (on) Colors.Night else Colors.Chalk
    val need = Rules.needText(level, room)
    val status = if (upset) "Upset" else if (done) "Done" else ""
    val spoken = listOf(room.title, if (on) "on" else "off", "uses ${room.cost}", need, status).filter { it.isNotEmpty() }.joinToString(", ")
    Column(
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(back)
            .clickable(role = Role.Switch, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = spoken }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Gadget(room, on, art, if (on) Modifier.pop() else Modifier)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Bolt(16.dp, ink)
                    Label("${room.cost}", 18, 22, weight = FontWeight.Bold, color = ink)
                }
                if (room.noisy && Room.CRADLE in level.rooms) LoudIcon(20.dp, ink)
            }
            Face(room.person, face, art, Modifier.sulk(upset))
        }
        Column {
            Label(room.title, 16, 19, weight = FontWeight.Bold, color = ink, maxLines = 1)
            Label(need, 14, 17, color = if (on) Color(0xFF3B2A00) else Colors.Soft, maxLines = 1)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (level.turns > 6) 3.dp else 5.dp)) {
            for (turn in 0 until level.turns) Pip(turn, room, evening, on)
            Spacer(Modifier.weight(1f))
            if (status.isNotEmpty()) Label(status, 14, 14, weight = FontWeight.SemiBold, color = ink)
        }
    }
}

/** One dot for each turn: filled when it was on, square when it was missed, bright when it is wanted. */
@Composable
private fun Pip(turn: Int, room: Room, evening: Evening, on: Boolean) {
    val need = evening.level.needs.getValue(room)
    val wanted = (need is Need.Window && turn in need.turns) || (need is Need.Nap && turn in need.turns)
    val past = turn < evening.turn
    val ran = past && room in evening.history[turn]
    val woken = past && need is Need.Nap && wanted && evening.history[turn].any(Room::noisy)
    val missed = woken || (past && wanted && !ran)
    val edge = when {
        missed -> if (on) Color(0xFFA32100) else Colors.CoralText
        ran || (wanted && !past) -> if (on) Color(0xFF5A3D00) else Colors.Lamp
        else -> if (on) Color(0xFF8A6418) else Colors.Ash
    }
    val shape = RoundedCornerShape(if (missed) 1.dp else 6.dp)
    Box(Modifier.size(if (evening.level.turns > 6) 10.dp else 12.dp).background(if (ran || missed) edge else Color.Transparent, shape).border(2.dp, edge, shape))
}
