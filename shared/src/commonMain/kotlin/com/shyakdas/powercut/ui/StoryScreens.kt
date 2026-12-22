package com.shyakdas.powercut.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shyakdas.powercut.core.Game
import com.shyakdas.powercut.core.GameState
import com.shyakdas.powercut.core.Lesson
import com.shyakdas.powercut.core.Person
import com.shyakdas.powercut.core.Room
import com.shyakdas.powercut.core.Screen
import com.shyakdas.powercut.core.Words
import com.shyakdas.powercut.core.load

private val Panel = 232.dp

private const val SAD_PAGE = 3
private const val INVERTER_PAGE = 4

/** The story and the demo happen in one place: the same city, the same house, the same family. */
@Composable
fun StoryScreen(state: GameState, game: Game) {
    val step = state.lesson.takeIf { state.screen == Screen.LESSON }
    val page = state.storyPage
    val power = when {
        step == Lesson.DONE -> Power.BACK
        step != null -> Power.OUT
        page < Words.CUT_PAGE -> Power.EVENING
        else -> Power.CUT
    }
    val zoom = if (step != null || page == Words.MEET_PAGE || page > Words.CUT_PAGE) 1f else if (page < 0) 0.42f else 0.55f
    Box(Modifier.fillMaxSize()) {
        City(
            power,
            { feeling(it, step, page, state.met) },
            Modifier.fillMaxSize().padding(bottom = Panel),
            zoom,
            lit = step?.on.orEmpty().map { it.person }.toSet(),
        )
        InTheHouse(Panel) {
            when {
                step != null -> Demo(step, game)
                page == Words.MEET_PAGE -> Hello(state.met, game)
                page == SAD_PAGE -> listOf(Room.FAN, Room.TV, Room.FRIDGE).forEachIndexed { i, room ->
                    Wish(windowOf(room.person), room, delay = 300L + i * 1100)
                }
                page == INVERTER_PAGE -> InverterBox(6, 6, Modifier.offset(45.dp, 214.dp).appear(500))
            }
        }
        if (step == Lesson.DONE) Confetti(Modifier.fillMaxSize())
        if (step == null) {
            Progress(page, game)
            if (page < 0) Title(Modifier.padding(start = 24.dp, top = 64.dp).rise(delay = 300, length = 900f))
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(Panel).floodDown(Colors.Night)) {
            if (step == null) StoryPanel(state, game) else DemoPanel(step, state, game)
        }
    }
}

private fun feeling(who: Person, step: Lesson?, page: Int, met: List<Person>): Mood = when {
    step == Lesson.DONE -> Mood.HAPPY
    step == Lesson.FAN_ON && who == Person.DADI -> Mood.SAD
    step != null && step >= Lesson.TV_ON && who == Person.PAPA -> Mood.SAD
    step != null -> Mood.OK
    page < Words.CUT_PAGE -> if (page != Words.MEET_PAGE || who in met) Mood.HAPPY else Mood.OK
    page == Words.CUT_PAGE -> Mood.OK
    page == INVERTER_PAGE -> Mood.OK
    else -> Mood.SAD
}

fun windowOf(who: Person, windows: List<HomeWindow> = homeWindows): HomeWindow = windows.first { it.who == who }

/** Puts things over the house that [City] draws at zoom 1, in its own numbers. [bottom] is the panel under the city. */
@Composable
fun BoxScope.InTheHouse(bottom: Dp, content: @Composable BoxScope.() -> Unit) = Box(
    Modifier.align(Alignment.BottomCenter).padding(bottom = bottom).size(HOME_WIDTH.dp, HOME_HEIGHT.dp),
    content = content,
)

/** The two words of the name. "Cut" loses its light now and then. */
@Composable
fun Title(modifier: Modifier = Modifier) = Row(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
    Label("Power", 60, 60, weight = FontWeight.Bold)
    Label("Cut", 60, 60, Modifier.flicker(), FontWeight.Bold, Colors.Lamp)
}

@Composable
private fun Progress(page: Int, game: Game) = Row(
    Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
) {
    for (step in Words.story.indices) {
        val color by animateColorAsState(if (step > page) Colors.Stone else Colors.Lamp, tween(400))
        Box(Modifier.weight(1f).height(6.dp).background(color, RoundedCornerShape(6.dp)))
    }
    PlainButton("Skip", game::finishStory, Modifier.width(56.dp), Colors.Chalk)
}

/** Everyone waits for a hello. The finger points at someone new each time. */
@Composable
private fun BoxScope.Hello(met: List<Person>, game: Game) {
    val next = helloOrder.firstOrNull { it !in met }
    for (window in homeWindows) {
        TapWindow(window, "Say hello to ${window.who.displayName}") { game.meet(window.who) }
        if (window.who in met) NameTag(window)
    }
    met.lastOrNull()?.let { Bubble(windowOf(it), Words.hello.getValue(it)) }
    if (next != null) {
        val window = windowOf(next)
        TapHere(Modifier.offset((window.middle + 6).dp, (window.y + 22).dp).appear(1400, key = next))
    }
}

private val helloOrder = listOf(Person.DADI, Person.PAPA, Person.DIDI, Person.MAA, Person.CHHOTU)

@Composable
private fun NameTag(window: HomeWindow) = Box(
    Modifier.offset((window.middle - 38).dp, (window.y + 50).dp).size(76.dp, 22.dp).appear(0).background(Colors.Night, RoundedCornerShape(11.dp)),
    contentAlignment = Alignment.Center,
) { Label(window.who.displayName, 15, 20, weight = FontWeight.Bold, color = Colors.Lamp) }

/** One window of the house as a button. */
@Composable
fun TapWindow(window: HomeWindow, description: String, onClick: () -> Unit) = Box(
    Modifier.offset((window.x - 8).dp, (window.y - 8).dp).size((window.width + 16).dp, (window.height + 20).dp)
        .clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = description },
)

/** What someone says, over their window. */
@Composable
fun Bubble(window: HomeWindow, text: String) = Box(
    Modifier.offset((window.middle - 130).dp, (window.y - 100).dp).size(260.dp, 90.dp).appear(0, key = text),
    contentAlignment = Alignment.BottomCenter,
) {
    Label(text, 17, 24, Modifier.speech().padding(horizontal = 14.dp, vertical = 8.dp), FontWeight.Bold, Colors.Night, TextAlign.Center)
}

/** What someone misses, over their window. */
@Composable
private fun Wish(window: HomeWindow, room: Room, delay: Long) = Box(
    Modifier.offset((window.middle + 18).dp, (window.y - 44).dp).appear(delay),
) {
    Box(Modifier.speech().padding(horizontal = 12.dp, vertical = 6.dp)) { Gadget(room, false, 44.dp, Modifier.sulk(true)) }
}

/** A white bubble with a small tail in the middle of the lower edge. */
fun Modifier.speech(): Modifier = drawBehind {
    val round = 14.dp.toPx()
    val middle = size.width / 2
    drawRoundRect(Colors.Chalk, cornerRadius = CornerRadius(round))
    val tail = Path().apply {
        moveTo(middle - round * 0.7f, size.height - 1)
        lineTo(middle + round * 0.7f, size.height - 1)
        lineTo(middle, size.height + round * 0.8f)
        close()
    }
    drawPath(tail, Colors.Chalk)
}

@Composable
private fun StoryPanel(state: GameState, game: Game) {
    val page = state.storyPage
    Column(
        Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Caption(if (page < 0) "One city. One family.\nOne very long evening." else Words.story[page])
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(if (state.progress.muted) "Voice off" else "Voice on", game::toggleSound, Modifier.width(112.dp), Looks.Quiet, size = 16)
            val last = page == Words.story.lastIndex
            TextButton(
                if (last) "Save the evening" else "Next",
                game::storyNext,
                Modifier.weight(1f).beat(last),
                if (last) Looks.Main else Looks.Quiet,
                shines = last,
            )
        }
    }
}

@Composable
fun Caption(text: String) = Label(
    text,
    26,
    33,
    Modifier.rise(distance = 14f, length = 350f, key = text).semantics { liveRegion = LiveRegionMode.Polite },
    FontWeight.Bold,
)

/** The first evening: two people, one inverter, and a limit to find out about. */
@Composable
private fun BoxScope.Demo(step: Lesson, game: Game) {
    val target = step.tap?.person
    for (room in listOf(Room.FAN, Room.TV)) {
        val state = if (room in step.on) "on" else "off"
        if (step != Lesson.DONE) TapWindow(windowOf(room.person), "${room.title}, $state") { game.tapLessonRoom(room) }
        val window = windowOf(room.person)
        if (step >= Lesson.TV_ON || room == Room.FAN) {
            if (room == Room.TV) {
                Gadget(room, room in step.on, 42.dp, Modifier.offset((window.x + 24).dp, (window.y + 12).dp))
            } else {
                Gadget(room, room in step.on, 30.dp, Modifier.offset((window.x + 2).dp, (window.y + 1).dp))
            }
        }
    }
    when (step) {
        Lesson.FAN_ON -> Bubble(windowOf(Person.DADI), Words.ask.getValue(Person.DADI))
        Lesson.WAIT -> Bubble(windowOf(Person.DADI), Words.thanks.getValue(Person.DADI))
        Lesson.TV_ON -> Bubble(windowOf(Person.PAPA), Words.ask.getValue(Person.PAPA))
        Lesson.WAIT_AGAIN -> Bubble(windowOf(Person.PAPA), Words.thanks.getValue(Person.PAPA))
        Lesson.FAN_OFF, Lesson.TV_AGAIN, Lesson.DONE -> Unit
    }
    if (target != null) {
        val window = windowOf(target)
        TapHere(Modifier.offset((window.middle + 10).dp, (window.y + 20).dp).appear(700, key = step))
    }
}

@Composable
private fun DemoPanel(step: Lesson, state: GameState, game: Game) = Column(
    Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 12.dp),
    verticalArrangement = Arrangement.SpaceBetween,
) {
    val done = step == Lesson.DONE
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f).height(66.dp), contentAlignment = Alignment.CenterStart) { Caption(Words.lesson.getValue(step)) }
        IconButton("Say it again", game::sayLesson, 44.dp) { SpeakerIcon(22.dp) }
    }
    if (!done) Meter(step, state.trips)
    val waiting = step == Lesson.WAIT || step == Lesson.WAIT_AGAIN
    TextButton(
        if (done) "Continue" else "Wait 10 minutes",
        game::lessonNext,
        Modifier.fillMaxWidth().beat(waiting || done),
        if (waiting || done) Looks.Main else Looks.Waiting,
        shines = waiting || done,
    )
}

/** What the inverter gives. After a try that was too much, it says what was missing. */
@Composable
private fun Meter(step: Lesson, trips: Int) = Row(
    Modifier.fillMaxWidth().shake(trips),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
) {
    val tooMuch = step == Lesson.FAN_OFF
    Label(if (tooMuch) "Fan 2 + TV 3 = 5" else "Inverter", 16, 24, Modifier.width(132.dp), FontWeight.SemiBold, if (tooMuch) Colors.CoralText else Colors.Soft)
    for (cell in 0 until Lesson.LIMIT) {
        val color by animateColorAsState(if (tooMuch) Colors.Coral else if (cell < step.on.load) Colors.Lamp else Colors.Slate, tween(250))
        Box(Modifier.weight(1f).height(18.dp).background(color, RoundedCornerShape(5.dp)))
    }
    Label("${Lesson.LIMIT} max", 16, 24, Modifier.width(52.dp), FontWeight.SemiBold, Colors.Soft)
}
