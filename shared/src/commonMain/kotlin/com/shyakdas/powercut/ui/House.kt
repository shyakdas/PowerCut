package com.shyakdas.powercut.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.shyakdas.powercut.core.Person

/** EVENING is before the cut, OUT is the cut (only Dadi's room has light), BACK is "Light aa gayi!" */
enum class Power { EVENING, OUT, BACK }

private const val WIDTH = 390f
private const val HEIGHT = 400f

private class Window(val who: Person, val x: Float, val y: Float, val width: Float = 88f)

private val windows = listOf(
    Window(Person.PAPA, 118f, 132f, 168f),
    Window(Person.DADI, 98f, 224f),
    Window(Person.DIDI, 218f, 224f),
    Window(Person.MAA, 98f, 318f),
    Window(Person.CHHOTU, 218f, 318f),
)

private class Street(val sky: Color, val moon: Color, val wire: Color, val tank: Color, val wall: Color, val trim: Color, val glass: Color)

private val dark = Street(
    Colors.Night, Colors.Cream, Colors.Dust, Color(0xFF000000), Colors.Slate, Colors.Dust, Color(0xFF1F1F1F),
)
private val bright = Street(
    Colors.Cream, Color(0xFFFFFFFF), Color(0xFF6B5420), Colors.Night, Color(0xFFC6974A), Color(0xFF6B5420), Color(0xFF8A6A2E),
)

/** The family home from the street. The windows flicker when the power goes or comes back. */
@Composable
fun House(power: Power, mood: Mood, modifier: Modifier = Modifier, scale: Float = 1f) {
    val clock = rememberClock(power)
    Canvas(modifier.size((WIDTH * scale).dp, (HEIGHT * scale).dp)) {
        at(0f, 0f, size.width, WIDTH) {
            val street = if (power == Power.BACK) bright else dark
            drawStreet(street)
            windows.forEachIndexed { i, window -> drawWindow(window, street.glass, light(power, window.who, i, clock.longValue), mood) }
        }
    }
}

/** How bright a window is, from 0 to 1. */
private fun light(power: Power, who: Person, index: Int, ms: Long): Float = when {
    power == Power.BACK -> keyframes((ms - 200 - index * 130) / 700f, 0f to 0f, 0.18f to 1f, 0.3f to 0.15f, 0.48f to 1f)
    power == Power.EVENING || who == Person.DADI -> 1f
    else -> keyframes((ms - 500 - index * 140) / 900f, 0f to 1f, 0.3f to 0.2f, 0.42f to 1f, 0.6f to 0.1f, 0.7f to 0.8f, 1f to 0f)
}

private fun DrawScope.drawStreet(street: Street) {
    drawCircle(street.moon, 20f, Offset(322f, 46f))
    drawCircle(street.sky, 18f, Offset(331f, 39f))
    line("M0 82 Q90 120 176 84 M0 98 Q90 138 176 92", street.wire, 2f)
    line("M26 396 V62 M8 80 h36 M12 96 h28", street.wire, 6f)
    line("M176 108 V78 M160 84 h32", street.wire, 4f)
    drawRoundRect(street.tank, Offset(244f, 66f), Size(70f, 38f), CornerRadius(8f))
    line("M246 78h66M246 90h66", street.wall, 2f)
    line("M254 106v2M304 106v2", street.wire, 5f)
    drawRoundRect(street.trim, Offset(66f, 108f), Size(272f, 12f), CornerRadius(4f))
    drawRect(street.wall, Offset(74f, 120f), Size(256f, 280f))
    drawRoundRect(street.trim, Offset(66f, 204f), Size(272f, 8f), CornerRadius(3f))
    drawRoundRect(street.trim, Offset(66f, 298f), Size(272f, 8f), CornerRadius(3f))
    // The road runs off both sides, so it reaches the edges of a tablet too.
    drawRect(street.trim, Offset(-WIDTH * 2, 392f), Size(WIDTH * 5, 8f))
}

private fun DrawScope.drawWindow(window: Window, glass: Color, light: Float, mood: Mood) {
    val corner = Offset(window.x, window.y)
    val size = Size(window.width, 64f)
    val round = CornerRadius(8f)
    drawRoundRect(glass, corner, size, round)
    if (light > 0f) drawRoundRect(Colors.Lamp.copy(alpha = light), corner, size, round)
    at(window.x + window.width / 2 - 28f, window.y + 8f, 56f, 64f) { drawFace(window.who, mood) }
    // In the dark you can still just see them.
    if (light < 1f) drawRoundRect(glass.copy(alpha = 0.55f * (1f - light)), corner, size, round)
}
