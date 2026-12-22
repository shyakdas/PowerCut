package com.shyakdas.powercut.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shyakdas.powercut.core.Chapter
import com.shyakdas.powercut.core.Game
import com.shyakdas.powercut.core.GameState
import com.shyakdas.powercut.core.Person
import com.shyakdas.powercut.core.Words
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val Panel = 232.dp

/** New guests stand at the door with their bags. The player says namaste to each one, then lets them in. */
@Composable
fun ChapterScreen(state: GameState, game: Game) {
    val chapter = state.chapter
    val page = state.storyPage
    Box(Modifier.fillMaxSize()) {
        City(Power.EVENING, { Mood.HAPPY }, Modifier.fillMaxSize().padding(bottom = Panel), zoom = 0.8f)
        InTheHouse(Panel) {
            chapter.guests.forEachIndexed { i, guest -> Visitor(i, guest, state, game) }
            state.met.lastOrNull()?.takeIf { page == Chapter.MEET_PAGE }?.let { Say(placeOf(it, chapter), it) }
            val next = chapter.guests.firstOrNull { it !in state.met }
            if (page == Chapter.MEET_PAGE && next != null) {
                TapHere(Modifier.offset((placeOf(next, chapter) - 18).dp, 284.dp).appear(1500, key = next))
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.rise(delay = 200)) {
                Label("Chapter ${chapter.number}", 18, 26, weight = FontWeight.SemiBold, color = Colors.Soft)
                Label(chapter.title, 44, 46, weight = FontWeight.Bold, color = Colors.Lamp)
            }
            PlainButton("Skip", game::finishChapter, Modifier.width(56.dp), Colors.Chalk)
        }
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(Panel).floodDown(Colors.Night)
                .padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Caption(chapter.pages[page])
            val last = page == chapter.pages.lastIndex
            TextButton(
                if (last) chapter.start else "Next",
                game::chapterNext,
                Modifier.fillMaxWidth().beat(last),
                if (last) Looks.Main else Looks.Quiet,
                shines = last,
            )
        }
    }
}

/** The middle of each guest, spread over the width of the house. */
private fun placeOf(who: Person, chapter: Chapter): Int {
    val wide = HOME_WIDTH.toInt() / chapter.guests.size
    return wide * chapter.guests.indexOf(who) + wide / 2
}

private val bags = listOf(Color(0xFF8A5A3C), Color(0xFFC23B8E), Color(0xFF6FB7FF), Color(0xFF6BBF59))

/** Walks in from the right with little hops, then waits behind the luggage. */
@Composable
private fun BoxScope.Visitor(index: Int, who: Person, state: GameState, game: Game) {
    val clock = rememberClock()
    val met = who in state.met
    val size = if (who == Person.GOLU) 72 else 96
    Box(
        Modifier
            .offset((placeOf(who, state.chapter) - 48).dp, 246.dp)
            .size(96.dp, 150.dp)
            .graphicsLayer {
                val p = ((clock.longValue - 300 - index * 420) / 1300f).coerceIn(0f, 1f)
                translationX = (1 - p) * 420 * density
                translationY = if (p < 1f) -10 * density * abs(sin(p * 5 * PI)).toFloat() else 0f
            }
            .clickable(role = Role.Button) { game.meet(who) }
            .semantics { contentDescription = "Say namaste to ${who.displayName}" },
    ) {
        val mood = if (who == Person.GOLU) Mood.SAD else if (met) Mood.HAPPY else Mood.OK
        Face(who, mood, size.dp, Modifier.align(Alignment.TopCenter).offset(y = (100 - size).dp))
        Canvas(Modifier.align(Alignment.BottomCenter).size(76.dp, 60.dp)) {
            at(0f, 0f, this.size.width, 64f) { drawLuggage(gift = state.chapter.number == 3, bags[index % bags.size]) }
        }
        if (met) {
            Box(
                Modifier.align(Alignment.BottomCenter).size(94.dp, 24.dp).appear(0).background(Colors.Night, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) { Label(who.displayName, 15, 20, weight = FontWeight.Bold, color = Colors.Lamp, maxLines = 1) }
        }
    }
}

@Composable
private fun BoxScope.Say(middle: Int, who: Person) {
    // Near the edge the bubble stays on the screen.
    val left = (middle - 100).coerceIn(8, HOME_WIDTH.toInt() - 208)
    Box(Modifier.offset(left.dp, 136.dp).size(200.dp, 96.dp).appear(0, key = who), contentAlignment = Alignment.BottomCenter) {
        Label(
            Words.hello.getValue(who),
            17,
            24,
            Modifier.speech().padding(horizontal = 14.dp, vertical = 8.dp),
            FontWeight.Bold,
            Colors.Night,
            TextAlign.Center,
        )
    }
}
