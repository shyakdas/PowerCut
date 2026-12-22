package com.shyakdas.powercut.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shyakdas.powercut.core.Game
import com.shyakdas.powercut.core.GameState
import com.shyakdas.powercut.core.Lesson
import com.shyakdas.powercut.core.Person
import com.shyakdas.powercut.core.Room
import com.shyakdas.powercut.core.Words

@Composable
fun StoryScreen(state: GameState, game: Game) {
    val page = state.storyPage
    val bright = page == Words.story.lastIndex
    Column(Modifier.fillMaxSize()) {
        Column(if (bright) Modifier.floodUp(Colors.Cream) else Modifier) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (step in Words.story.indices) {
                    val color = if (step > page) Colors.Stone else if (bright) Colors.Night else Colors.Lamp
                    Box(Modifier.weight(1f).height(6.dp).background(color, RoundedCornerShape(6.dp)))
                }
                PlainButton("Skip", game::finishStory, Modifier.width(56.dp), if (bright) Colors.Night else Colors.Chalk)
            }
            Box(Modifier.fillMaxWidth().height(424.dp), contentAlignment = Alignment.BottomCenter) { Picture(page) }
        }
        Column(
            Modifier.fillMaxWidth().weight(1f).floodDown(Colors.Night).padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Label(
                if (page < 0) Words.STORY_INTRO else Words.story[page],
                24,
                32,
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                FontWeight.SemiBold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(if (state.progress.muted) "Voice off" else "Voice on", game::toggleSound, Modifier.width(112.dp), Looks.Quiet, size = 16)
                TextButton(if (page < 0) "Start the story" else if (bright) "Let’s play" else "Next", game::storyNext, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Picture(page: Int) {
    when (page) {
        -1, 0 -> House(Power.EVENING, Mood.HAPPY)
        1 -> House(Power.OUT, Mood.OK)
        2 -> TooMuch()
        3 -> Column(Modifier.width(342.dp).fillMaxHeight(), verticalArrangement = Arrangement.SpaceEvenly) {
            listOf(Room.FAN, Room.TV, Room.FRIDGE).forEachIndexed { i, room ->
                Row(
                    Modifier.fillMaxWidth().rise(delay = i * 1200L).background(Colors.Card, RoundedCornerShape(24.dp))
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Face(room.person, Mood.SAD, 92.dp)
                    ArrowIcon(32.dp)
                    Gadget(room, false, 76.dp)
                }
            }
        }
        4 -> HowToTap()
        else -> House(Power.BACK, Mood.HAPPY)
    }
}

/** The TV and the fridge need 7, and the inverter gives 6. */
@Composable
private fun TooMuch() {
    Column(
        Modifier.width(342.dp).fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Gadget(Room.TV, true, 124.dp, lamp = true)
            Label("+", 36, 40, weight = FontWeight.Bold)
            Gadget(Room.FRIDGE, true, 124.dp, lamp = true)
        }
        Row(Modifier.shake(1), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (step in 1..7) Box(Modifier.size(40.dp).background(if (step > 6) Colors.Coral else Colors.Lamp, RoundedCornerShape(8.dp)))
        }
        Label("They need 7. The inverter gives 6.", 18, 28, weight = FontWeight.SemiBold)
    }
}

/** A finger taps the room, then taps wait. */
@Composable
private fun HowToTap() {
    val clock = rememberClock()
    Box(Modifier.size(300.dp, 400.dp)) {
        Box(Modifier.offset(y = 40.dp).fillMaxWidth().height(240.dp).clip(RoundedCornerShape(24.dp)).background(Colors.Card)) {
            Box(
                Modifier.fillMaxSize()
                    .graphicsLayer { alpha = keyframes(clock.longValue / 3800f, 0.18f to 0f, 0.26f to 1f) }
                    .background(Colors.Lamp),
            )
            Row(Modifier.fillMaxSize(), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
                Gadget(Room.FAN, true, 112.dp)
                Face(Person.DADI, Mood.HAPPY, 112.dp)
            }
        }
        Box(
            Modifier.offset(y = 304.dp).fillMaxWidth().height(56.dp).background(Colors.Lamp, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) { Label("Wait 10 minutes", 18, 26, weight = FontWeight.Bold, color = Colors.Night) }
        Box(
            Modifier
                .offset(126.dp, 160.dp)
                .graphicsLayer {
                    val p = clock.longValue / 3800f
                    alpha = keyframes(p, 0f to 0f, 0.14f to 1f)
                    translationX = density * keyframes(p, 0f to 60f, 0.14f to 0f)
                    translationY = density * keyframes(p, 0f to 60f, 0.14f to 0f, 0.46f to 0f, 0.66f to 176f)
                    val press = keyframes(p, 0.14f to 1f, 0.18f to 0.8f, 0.22f to 1f, 0.68f to 1f, 0.72f to 0.8f, 0.78f to 1f)
                    scaleX = press
                    scaleY = press
                }
                .size(48.dp)
                .background(Color(0xFFFFFFFF), CircleShape)
                .border(4.dp, Colors.Night, CircleShape),
        )
    }
}

/** Level 1 is a lesson with one room and one button. */
@Composable
fun LessonScreen(state: GameState, game: Game) {
    val step = state.lesson
    val on = step != Lesson.TAP_ROOM
    val done = step == Lesson.DONE
    val back by animateColorAsState(if (on) Colors.Lamp else Colors.Card, tween(300))
    val (title, body) = when (step) {
        Lesson.TAP_ROOM -> "Dadi is too hot" to "Tap her room to run the fan on the inverter."
        Lesson.WAIT -> "Now let time pass" to "Each wait is 10 minutes and uses battery."
        Lesson.DONE -> "Light aa gayi!" to "Dadi is happy. Next time, more people will want power."
    }
    Column(
        Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Label("Level 1", 16, 24, color = Colors.Soft)
                ChunkyButton(game::sayLesson, Modifier.width(108.dp), Looks.Quiet, 44.dp, lip = 4.dp) {
                    SpeakerIcon(20.dp)
                    Spacer(Modifier.width(8.dp))
                    Label("Say it", 16, 24, weight = FontWeight.SemiBold)
                }
            }
            Label(title, 36, 40, Modifier.padding(top = 4.dp).semantics { liveRegion = LiveRegionMode.Polite }, FontWeight.Bold)
            Label(body, 18, 28, Modifier.padding(top = 8.dp).height(56.dp))
        }
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .beat(!on)
                .clip(RoundedCornerShape(24.dp))
                .background(back)
                .clickable(enabled = !done, role = Role.Switch, onClick = game::tapLessonRoom)
                .semantics(mergeDescendants = true) { contentDescription = "Dadi’s fan, " + if (on) "on" else "off" }
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Gadget(Room.FAN, on, 132.dp)
            Face(Person.DADI, if (on) Mood.HAPPY else Mood.SAD, 172.dp)
            Label("Dadi’s fan", 20, 28, weight = FontWeight.SemiBold, color = if (on) Colors.Night else Colors.Chalk)
        }
        TextButton(
            if (done) "See all levels" else "Wait 10 minutes",
            game::lessonNext,
            Modifier.fillMaxWidth().beat(step == Lesson.WAIT),
            if (on) Looks.Main else Looks.Waiting,
        )
    }
}
