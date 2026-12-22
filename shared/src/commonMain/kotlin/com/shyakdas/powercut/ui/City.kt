package com.shyakdas.powercut.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.shyakdas.powercut.core.Person
import kotlin.math.PI
import kotlin.math.sin

/** EVENING is before the cut, CUT is all dark, OUT is the cut with the inverter running, BACK is "Light aa gayi!" */
enum class Power { EVENING, CUT, OUT, BACK }

/** The family home is drawn in a space this big. Its windows are at the places in [homeWindows]. */
const val HOME_WIDTH = 390f
const val HOME_HEIGHT = 400f
private const val ROAD = 392f

class HomeWindow(val who: Person, val x: Float, val y: Float, val width: Float = 88f) {
    val height = 64f
    val middle get() = x + width / 2
}

val homeWindows = listOf(
    HomeWindow(Person.PAPA, 118f, 132f, 168f),
    HomeWindow(Person.DADI, 98f, 224f),
    HomeWindow(Person.DIDI, 218f, 224f),
    HomeWindow(Person.MAA, 98f, 318f),
    HomeWindow(Person.CHHOTU, 218f, 318f),
)

/** Six people at most: Papa's wide room is split in two, and guests take the rooms of whoever is out. */
fun windowsFor(people: List<Person>): List<HomeWindow> {
    val guests = people.filter { it.guest }.toMutableList()
    if (guests.isEmpty()) return homeWindows
    val spare = guests.removeAt(0)
    val family = Person.family.map { if (it in people || guests.isEmpty()) it else guests.removeAt(0) }
    return (listOf(family[0], spare) + family.drop(1)).mapIndexed { i, who ->
        HomeWindow(who, if (i % 2 == 0) 98f else 218f, listOf(132f, 224f, 318f)[i / 2])
    }
}

private class Street(
    val sky: List<Color>, val far: Color, val near: Color, val glass: Color,
    val moon: Color, val cloud: Color, val wire: Color, val tank: Color, val wall: Color, val trim: Color, val stars: Float,
)

private val evening = Street(
    listOf(Color(0xFF2B2057), Color(0xFF47306F), Color(0xFF7A4377)), Color(0xFF39275F), Color(0xFF231848), Color(0xFF3A2E63),
    Color(0xFFFFE9B8), Color(0xFF5B3D80), Color(0xFF120D26), Color(0xFF120D26), Color(0xFF54427F), Color(0xFF7A66A8), 0.35f,
)
private val dark = Street(
    listOf(Color(0xFF17122B), Color(0xFF1C1636), Color(0xFF241C45)), Color(0xFF1B1534), Color(0xFF110D22), Color(0xFF1C1637),
    Color(0xFFFFE9B8), Color(0xFF282047), Color(0xFF4B4078), Color(0xFF0B0818), Color(0xFF382E60), Color(0xFF5A4E8A), 1f,
)
private val bright = Street(
    listOf(Color(0xFFFFE9B8), Color(0xFFFFDC93), Color(0xFFFFCB6B)), Color(0xFFEDB45E), Color(0xFFB9783A), Color(0xFF8F5829),
    Color(0xFFFFFFFF), Color(0xFFFFF6DF), Color(0xFF6B4420), Color(0xFF4A2D5E), Color(0xFFA05C8A), Color(0xFF6A3E78), 0f,
)

private class Block(val x: Float, val width: Float, val height: Float, val number: Int)

/** The same city every time, but no two buildings alike. */
private val farBlocks = List(30) { Block(-700f + it * 60f, 64f, 210f + it * 53 % 7 * 34f, it) }
private val nearBlocks = List(15) { Block(-680f + it * 122f, 104f, 130f + it * 37 % 6 * 34f, it) }.filter { it.x + it.width < 58f || it.x > 346f }

/**
 * The whole city, standing on the bottom edge and as wide as [modifier]. [zoom] 1 shows the family home, less shows more city.
 * [mood] is how each person feels in the dark.
 * [lit] are the rooms the inverter runs. [share] is how much of the city has light in Power.OUT, from 0 to 1.
 * Without the [home] it is a quiet backdrop for words and buttons.
 */
@Composable
fun City(
    power: Power,
    mood: (Person) -> Mood,
    modifier: Modifier = Modifier,
    zoom: Float = 1f,
    lit: Set<Person> = setOf(Person.DADI),
    share: Float = 0f,
    home: Boolean = true,
    windows: List<HomeWindow> = homeWindows,
) {
    val street = when (power) {
        Power.EVENING -> evening
        Power.CUT, Power.OUT -> dark
        Power.BACK -> bright
    }
    val since = rememberClock(power)
    val life = rememberClock()
    val near by animateFloatAsState(zoom, tween(1600))
    val top by animateColorAsState(street.sky[0], tween(1000))
    val middle by animateColorAsState(street.sky[1], tween(1000))
    val low by animateColorAsState(street.sky[2], tween(1000))
    Canvas(modifier) {
        val unit = size.width / HOME_WIDTH
        drawSky(street, top, middle, low, unit, life.longValue, moon = home)
        val scale = unit * near
        at(size.width / 2 - HOME_WIDTH / 2 * scale, size.height - HOME_HEIGHT * scale, scale, 1f) {
            for (block in farBlocks) drawBlock(block, street, street.far, 0.45f * light(power, block, share, since.longValue), life.longValue, false)
            for (block in nearBlocks) drawBlock(block, street, street.near, light(power, block, share, since.longValue), life.longValue, true)
            drawWires(street, life.longValue)
            if (home) {
                drawHome(street, life.longValue)
                windows.forEachIndexed { i, window ->
                    val shine = homeLight(power, window.who in lit, i, since.longValue)
                    val feeling = if (power == Power.OUT && window.who in lit) Mood.HAPPY else mood(window.who)
                    drawWindow(window, street, shine, feeling, power == Power.OUT, life.longValue)
                }
            }
            // The road runs off both sides, so it reaches the edges of a tablet too.
            drawRect(street.trim, Offset(-HOME_WIDTH * 4, ROAD), Size(HOME_WIDTH * 9, HOME_HEIGHT - ROAD))
            drawStreetLamp(street, if (power == Power.EVENING || power == Power.BACK) 1f else 1f - ((since.longValue - 700) / 200f).coerceIn(0f, 1f))
            if (home) drawTraffic(life.longValue, power != Power.BACK)
        }
    }
}

/** The light goes out, and comes back, street by street from left to right. */
private fun light(power: Power, block: Block, share: Float, ms: Long): Float {
    val turn = (ms - 250 - (block.x + 700) * 0.9f) / 500f
    return when (power) {
        Power.EVENING -> 1f
        Power.BACK -> keyframes(turn, 0f to 0f, 0.2f to 1f, 0.45f to 0.3f, 1f to 1f)
        Power.CUT -> keyframes(turn, 0f to 1f, 0.3f to 0.2f, 0.5f to 0.8f, 1f to 0f)
        Power.OUT -> if (block.number * 7 % 15 < share * 15) 0.8f else 0f
    }
}

private fun homeLight(power: Power, lit: Boolean, index: Int, ms: Long): Float = when {
    power == Power.EVENING || (power == Power.OUT && lit) -> 1f
    power == Power.BACK -> keyframes((ms - 200 - index * 130) / 700f, 0f to 0f, 0.18f to 1f, 0.3f to 0.15f, 0.48f to 1f)
    power == Power.OUT -> 0f
    else -> keyframes((ms - 700 - index * 140) / 900f, 0f to 1f, 0.3f to 0.2f, 0.42f to 1f, 0.6f to 0.1f, 0.7f to 0.8f, 1f to 0f)
}

/** -1 to 1 and back, once every [period]. */
private fun wave(ms: Long, period: Float, shift: Float = 0f) = sin((ms / period + shift) * 2 * PI).toFloat()

private fun DrawScope.drawSky(street: Street, top: Color, middle: Color, low: Color, unit: Float, ms: Long, moon: Boolean) {
    val height = size.height
    val side = -size.width * 2
    val all = size.width * 5
    drawRect(top, Offset(side, -height), Size(all, height * 2))
    drawRect(middle, Offset(side, height * 0.42f), Size(all, height * 0.58f))
    drawRect(low, Offset(side, height * 0.66f), Size(all, height * 0.34f))
    if (street.stars > 0f) {
        for (i in 0 until 46) {
            val twinkle = 0.55f + 0.45f * wave(ms, 2200f + i * 97, i * 0.37f)
            val spot = Offset(i * 137 % 390 * unit, (i * 89 % 100) / 100f * height * 0.6f - 20 * unit)
            drawCircle(Colors.Chalk.copy(alpha = street.stars * twinkle * 0.8f), (0.8f + i % 3 * 0.45f) * unit, spot)
        }
    }
    if (moon) drawMoon(street, unit, ms)
    for (i in 0 until 3) {
        val wide = size.width + 160 * unit
        val x = (ms / (34f + i * 9) * unit + i * 190 * unit + 90 * unit) % wide - 120 * unit
        at(x, height - (330 - i * 46) * unit, unit * (0.8f + i * 0.15f), 1f) {
            drawRoundRect(street.cloud, Offset(0f, 14f), Size(92f, 16f), CornerRadius(8f))
            drawCircle(street.cloud, 14f, Offset(34f, 16f))
            drawCircle(street.cloud, 10f, Offset(58f, 17f))
        }
    }
}

private fun DrawScope.drawMoon(street: Street, unit: Float, ms: Long) {
    val moon = Offset(size.width * 0.83f, size.height - 344 * unit)
    drawCircle(street.moon.copy(alpha = 0.07f), (58 + 2 * wave(ms, 5000f)) * unit, moon)
    drawCircle(street.moon.copy(alpha = 0.10f), 38 * unit, moon)
    drawCircle(street.moon, 21 * unit, moon)
    drawCircle(street.cloud.copy(alpha = 0.35f), 4 * unit, moon + Offset(-7 * unit, -4 * unit))
    drawCircle(street.cloud.copy(alpha = 0.35f), 2.6f * unit, moon + Offset(6 * unit, 7 * unit))
}

private fun DrawScope.drawBlock(block: Block, street: Street, wall: Color, light: Float, ms: Long, detailed: Boolean) {
    val top = ROAD - block.height
    drawRect(wall, Offset(block.x, top), Size(block.width, block.height))
    if (detailed) {
        drawRect(wall, Offset(block.x - 4, top - 5), Size(block.width + 8, 8f))
        when (block.number % 3) {
            0 -> drawRoundRect(wall, Offset(block.x + 14, top - 28), Size(34f, 22f), CornerRadius(5f))
            1 -> {
                drawLine(wall, Offset(block.x + 70, top), Offset(block.x + 70, top - 36), 3f, StrokeCap.Round)
                drawLine(wall, Offset(block.x + 58, top - 28), Offset(block.x + 82, top - 28), 3f, StrokeCap.Round)
            }
            else -> drawRect(wall, Offset(block.x + 40, top - 22), Size(40f, 20f))
        }
    }
    val columns = if (detailed) 3 else 2
    val gap = block.width / columns
    val pane = if (detailed) Size(17f, 20f) else Size(12f, 13f)
    var y = top + 14
    var row = 0
    while (y < ROAD - 26) {
        for (column in 0 until columns) {
            val code = block.number * 31 + row * 17 + column * 11
            val corner = Offset(block.x + gap * column + (gap - pane.width) / 2, y)
            if (detailed) drawRoundRect(street.glass, corner, pane, CornerRadius(2f))
            // A few people are out, and now and then someone switches a lamp on or off.
            val home = code % 4 != 0 && (code % 9 != 0 || wave(ms, 9000f, code * 0.13f) > 0)
            if (home && light > 0.02f) drawRoundRect(glows[code % glows.size].copy(alpha = light), corner, pane, CornerRadius(2f))
        }
        y += pane.height + 14
        row++
    }
}

private val glows = listOf(Color(0xFFFFCB3D), Color(0xFFFFDC8A), Color(0xFFFFB347))

private fun DrawScope.drawWires(street: Street, ms: Long) {
    val sway = 5 * wave(ms, 3400f)
    for (drop in listOf(0f, 14f)) {
        val wires = Path().apply {
            moveTo(-360f, 78f + drop)
            quadraticTo(-160f, 150f + sway + drop, 26f, 80f + drop)
            quadraticTo(100f, 124f - sway + drop, 176f, 84f + drop / 2)
            moveTo(26f, 80f + drop)
            quadraticTo(200f, 62f + sway + drop, 420f, 40f + drop)
            quadraticTo(600f, 110f - sway + drop, 760f, 80f + drop)
        }
        drawPath(wires, street.wire, style = Stroke(1.8f, cap = StrokeCap.Round))
    }
    line("M26 396 V62 M8 80 h36 M12 94 h28", street.wire, 6f)
    line("M-360 396 V62 M-378 78 h36 M-374 92 h28 M760 396 V62 M742 80 h36", street.wire, 6f)
}

private fun DrawScope.drawHome(street: Street, ms: Long) {
    line("M176 108 V78 M160 84 h32", street.wire, 4f)
    drawRoundRect(street.tank, Offset(244f, 66f), Size(70f, 38f), CornerRadius(8f))
    line("M246 78h66M246 90h66", street.wall, 2f)
    line("M254 106v2M304 106v2", street.wire, 5f)
    drawCat(street.tank, ms)
    drawRoundRect(street.trim, Offset(66f, 108f), Size(272f, 12f), CornerRadius(4f))
    drawRect(street.wall, Offset(74f, 120f), Size(256f, 272f))
    drawRoundRect(street.trim, Offset(66f, 204f), Size(272f, 8f), CornerRadius(3f))
    drawRoundRect(street.trim, Offset(66f, 298f), Size(272f, 8f), CornerRadius(3f))
}

/** She sits on the roof, looks around, and swings her tail. */
private fun DrawScope.drawCat(color: Color, ms: Long) = at(86f, 84f, 1f, 1f) {
    val tail = Path().apply {
        moveTo(20f, 23f)
        quadraticTo(36f, 24f, 33f + 5 * wave(ms, 2600f), 8f)
    }
    drawPath(tail, color, style = Stroke(3.4f, cap = StrokeCap.Round))
    fill("M4 24 C4 13 9 11 13 11 C20 11 23 17 23 24 Z", color)
    val look = 1.5f * wave(ms, 7000f)
    at(look, 0f, 1f, 1f) {
        fill("M1 0 L5 3 H10 L14 0 V8 C14 12 11 14 7.5 14 C4 14 1 12 1 8 Z", color)
        if ((ms + 700) % 4100 > 160) {
            drawCircle(Colors.Lamp, 1.3f, Offset(5f, 7.5f))
            drawCircle(Colors.Lamp, 1.3f, Offset(10f, 7.5f))
        }
    }
}

private fun DrawScope.drawWindow(window: HomeWindow, street: Street, light: Float, mood: Mood, candles: Boolean, ms: Long) {
    val corner = Offset(window.x, window.y)
    val size = Size(window.width, window.height)
    val round = CornerRadius(8f)
    drawRoundRect(street.tank, corner, size, round)
    if (light > 0f) {
        drawRoundRect(Colors.Lamp.copy(alpha = 0.18f * light), corner - Offset(7f, 7f), Size(size.width + 14, size.height + 14), CornerRadius(14f))
        drawRoundRect(Colors.Lamp.copy(alpha = light), corner, size, round)
        // The match throws a moving light into Papa's room.
        if (window.who == Person.PAPA) {
            drawRoundRect(Color(0xFF6FB7FF).copy(alpha = light * (0.16f + 0.14f * wave(ms, 900f) * wave(ms, 2300f))), corner, size, round)
        }
    }
    val shift = window.who.ordinal * 0.23f
    val hop = if (mood == Mood.HAPPY) 2.2f * wave(ms, 1100f, shift) else 0.9f * wave(ms, 3000f, shift)
    at(window.middle - 28f + 2 * wave(ms, 5200f, shift), window.y + 8f, 56f, 64f) { drawFace(window.who, mood, isBlinking(window.who, ms), hop) }
    // In the dark you can still just see them.
    if (light < 1f) drawRoundRect(street.tank.copy(alpha = 0.5f * (1f - light)), corner, size, round)
    if (candles && light < 0.5f) drawCandle(window.x + 13f, window.y + window.height - 4, ms + window.who.ordinal * 770)
    drawRoundRect(street.trim, Offset(window.x - 4, window.y + window.height - 3), Size(window.width + 8, 6f), CornerRadius(2f))
}

private fun DrawScope.drawCandle(x: Float, y: Float, ms: Long) {
    val dance = wave(ms, 420f) * wave(ms, 1300f)
    drawCircle(Color(0xFFFFB347).copy(alpha = 0.16f + 0.05f * dance), 19f, Offset(x, y - 15))
    drawRect(Colors.Soft, Offset(x - 2.5f, y - 10), Size(5f, 10f))
    val flame = Path().apply {
        moveTo(x, y - 21 - dance * 2)
        quadraticTo(x + 5, y - 13, x, y - 10)
        quadraticTo(x - 5, y - 13, x, y - 21 - dance * 2)
    }
    drawPath(flame, Color(0xFFFFB347))
}

private fun DrawScope.drawStreetLamp(street: Street, light: Float) {
    if (light > 0f) {
        fill("M352 318 L322 392 H374 L360 318 Z", Colors.Lamp.copy(alpha = 0.16f * light))
        drawCircle(Colors.Lamp.copy(alpha = 0.25f * light), 14f, Offset(355f, 314f))
    }
    line("M372 392 V318 C372 306 360 304 355 308", street.wire, 4f)
    fill("M346 316 C346 306 364 306 364 316 Z", street.wire)
    drawRoundRect(if (light > 0f) Colors.Lamp else street.glass, Offset(348f, 315f), Size(14f, 4f), CornerRadius(2f))
}

/** A scooter goes one way, then an auto comes back the other way. */
private fun DrawScope.drawTraffic(ms: Long, night: Boolean) {
    val trip = ms % 17_000
    if (trip < 7_500) {
        at(-460f + trip * 0.18f, ROAD - 32 + wave(ms, 260f) * 0.5f, 0.72f, 1f) {
            if (night) fill("M52 18 L128 2 V44 L52 26 Z", Colors.Lamp.copy(alpha = 0.2f))
            drawCircle(Color(0xFF0B0818), 8f, Offset(10f, 36f))
            drawCircle(Color(0xFF0B0818), 8f, Offset(46f, 36f))
            line("M46 34 L42 12 h-6", Color(0xFFD6D0EA), 3f)
            fill("M2 30 C2 20 12 20 22 21 L28 30 H40 L38 14 H46 L50 32 H4 Z", Color(0xFFE5533D))
            fill("M14 22 C12 10 16 3 23 3 C28 3 29 8 28 12 L38 15 L37 19 L27 17 L25 22 L32 24 L31 31 H27 L26 27 Z", Color(0xFF37B6A5))
            drawCircle(Color(0xFFFFFFFF), 7f, Offset(24f, -3f))
            drawRoundRect(Color(0xFF231848), Offset(25f, -5f), Size(7f, 5f), CornerRadius(2f))
        }
    } else if (trip > 8_500 && trip < 16_500) {
        at(820f - (trip - 8_500) * 0.16f, ROAD - 39 + wave(ms, 220f) * 0.6f, 0.72f, 1f) {
            if (night) fill("M4 32 L-76 18 V54 L4 40 Z", Colors.Lamp.copy(alpha = 0.2f))
            fill("M14 6 C16 2 20 0 26 0 H66 C72 0 74 4 74 10 V28 H4 Z", Color(0xFF231848))
            fill("M16 8 H36 V24 H8 Z M41 8 H64 V24 H41 Z", Color(0xFF8FC7FF).copy(alpha = 0.55f))
            fill("M4 26 H76 V46 H2 C0 38 1 30 4 26 Z", Color(0xFFFFCB3D))
            fill("M2 38 H76 V46 H2 Z", Color(0xFF2F9E6E))
            drawCircle(Color(0xFF0B0818), 8f, Offset(14f, 46f))
            drawCircle(Color(0xFF0B0818), 8f, Offset(62f, 46f))
        }
    }
}

/** Marigold petals and paper, for "Light aa gayi!" */
@Composable
fun Confetti(modifier: Modifier = Modifier) {
    val clock = rememberClock()
    Canvas(modifier) {
        val ms = clock.longValue
        if (ms >= SETTLED) return@Canvas
        val unit = size.width / HOME_WIDTH
        for (i in 0 until 36) {
            val time = ms - 500 - i * 61
            if (time < 0) continue
            val fall = time * (0.09f + i % 5 * 0.018f) % 820
            val x = (i * 97 % 390 + 14 * wave(ms, 1700f, i * 0.31f)) * unit
            val color = petals[i % petals.size]
            val turn = 0.35f + 0.65f * kotlin.math.abs(wave(ms, 900f, i * 0.17f))
            drawRoundRect(color, Offset(x, (fall - 40) * unit), Size(9 * unit, 12 * turn * unit), CornerRadius(3 * unit))
        }
    }
}

private val petals = listOf(Color(0xFFFF8A3D), Color(0xFFE5533D), Color(0xFF37B6A5), Color(0xFF7A4FD0), Color(0xFFFFFFFF))
