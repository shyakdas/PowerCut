package com.shyakdas.powercut.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shyakdas.powercut.core.Person
import com.shyakdas.powercut.core.Room
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val parsed = mutableMapOf<String, Path>()

/** Turns SVG path text into a Path once, then reuses it. Drawing happens on one thread. */
private fun path(svg: String): Path = parsed.getOrPut(svg) { PathParser().parsePathString(svg).toPath() }

fun DrawScope.fill(svg: String, color: Color) = drawPath(path(svg), color)

fun DrawScope.line(svg: String, color: Color, width: Float) =
    drawPath(path(svg), color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))

/** Draws [block] in a square of [units] by [units], placed at [x], [y] and [size] wide. */
fun DrawScope.at(x: Float, y: Float, size: Float, units: Float, block: DrawScope.() -> Unit) = withTransform({
    translate(x, y)
    scale(size / units, size / units, Offset.Zero)
}) { block() }

// The family

enum class Mood { OK, HAPPY, SAD }

private class Look(skin: Long, shade: Long, cloth: Long) {
    val skin = Color(skin)
    val shade = Color(shade)
    val cloth = Color(cloth)
}

private val looks = mapOf(
    Person.DADI to Look(0xFFE3AE86, 0xFFCB9069, 0xFFF7F7F5),
    Person.PAPA to Look(0xFFC98A5E, 0xFFAF7148, 0xFF5B8DEF),
    Person.MAA to Look(0xFFDBA077, 0xFFC0835A, 0xFFE5533D),
    Person.DIDI to Look(0xFFD3966B, 0xFFB97B51, 0xFF37B6A5),
    Person.CHHOTU to Look(0xFFDBA077, 0xFFC0835A, 0xFFFF8A3D),
    Person.PHUPHA to Look(0xFFD49A6E, 0xFFB97E53, 0xFFB9A26A),
    Person.BUA to Look(0xFFDBA077, 0xFFC0835A, 0xFFC23B8E),
    Person.MAMA to Look(0xFFC98A5E, 0xFFAF7148, 0xFF6BBF59),
    Person.GOLU to Look(0xFFF0C09A, 0xFFDDA27A, 0xFF8FC7FF),
    Person.BUNTY to Look(0xFFB97B51, 0xFF9E6540, 0xFF2B2057),
    Person.PANDIT to Look(0xFFD3966B, 0xFFB97B51, 0xFFFF9A2E),
)

private val Ink = Color(0xFF1B1330)
private val BlackHair = Color(0xFF0B0C1C)
private val BrownHair = Color(0xFF3A1F1A)
private val SilverHair = Color(0xFFC9CBDD)

/** Each person blinks at their own time. */
fun isBlinking(who: Person, ms: Long): Boolean = (ms + 500 + who.ordinal * 1370) % (3300 + who.ordinal * 240) < 130

/** Everyone in the family is drawn in a 64 by 64 square. [hop] moves only the head and shoulders. */
fun DrawScope.drawFace(who: Person, mood: Mood, blink: Boolean = false, hop: Float = 0f) = at(0f, hop, 1f, 1f) {
    val look = looks.getValue(who)
    when (who) {
        Person.DADI -> {
            drawCircle(SilverHair, 7f, Offset(32f, 8f))
            fill("M12 34 C10 14 22 9 32 9 C42 9 54 14 52 34 Z", SilverHair)
        }
        Person.MAA -> fill("M10 54 C6 20 18 7 32 7 C46 7 58 20 54 54 Z", BlackHair)
        Person.DIDI -> {
            fill("M46 14 C62 12 64 32 56 46 C54 38 50 30 44 26 Z", BrownHair)
            fill("M12 36 C9 14 22 7 32 7 C43 7 55 14 52 36 Z", BrownHair)
        }
        Person.BUA -> {
            drawCircle(BrownHair, 9f, Offset(32f, 7f))
            drawCircle(Color(0xFFFFFFFF), 2.6f, Offset(25f, 4f))
            drawCircle(Color(0xFFFFFFFF), 2.6f, Offset(32f, 1f))
            drawCircle(Color(0xFFFFFFFF), 2.6f, Offset(39f, 4f))
            fill("M11 42 C8 16 20 9 32 9 C44 9 56 16 53 42 Z", BrownHair)
        }
        Person.BUNTY -> line("M12 34 C10 4 54 4 52 34", Color(0xFFE5533D), 4f)
        Person.PANDIT -> line("M32 14 C30 6 36 4 34 0", BlackHair, 3f)
        Person.PAPA, Person.CHHOTU, Person.PHUPHA, Person.MAMA, Person.GOLU -> Unit
    }
    fill("M8 64 C8 53 20 51 32 51 C44 51 56 53 56 64 Z", look.cloth)
    drawRoundRect(look.shade, Offset(26f, 44f), Size(12f, 12f), CornerRadius(5f))
    drawCircle(look.shade, 4f, Offset(14f, 34f))
    drawCircle(look.shade, 4f, Offset(50f, 34f))
    fill("M15 28 C15 17 22 13 32 13 C42 13 49 17 49 28 L49 34 C49 45 41 51 32 51 C23 51 15 45 15 34 Z", look.skin)
    when (who) {
        Person.DADI -> fill("M14 28 C16 18 26 17 32 12 C38 17 48 18 50 28 C48 12 40 9 32 9 C24 9 16 12 14 28 Z", SilverHair)
        Person.PAPA -> fill("M13 30 C10 12 22 6 34 7 C48 7 54 16 51 30 C49 22 46 19 40 19 C32 20 24 17 18 19 C15 22 14 25 13 30 Z", BlackHair)
        Person.MAA -> {
            fill("M13 34 C14 20 24 19 32 11 C40 19 50 20 51 34 C54 14 44 7 32 7 C20 7 10 14 13 34 Z", BlackHair)
            drawCircle(Color(0xFFD8362A), 2.4f, Offset(32f, 23f))
        }
        Person.DIDI -> fill("M13 30 C15 18 28 21 40 13 C46 17 49 21 51 30 C54 13 43 7 32 7 C20 7 10 14 13 30 Z", BrownHair)
        Person.CHHOTU -> fill(
            "M13 28 L12 16 L20 17 L21 7 L30 13 L36 5 L41 13 L50 9 L48 18 L53 20 L51 28 C46 21 40 20 32 20 C24 20 18 21 13 28 Z",
            BlackHair,
        )
        Person.PHUPHA -> {
            fill("M13 34 C10 24 13 18 18 16 C16 22 16 28 15 34 Z", SilverHair)
            fill("M51 34 C54 24 51 18 46 16 C48 22 48 28 49 34 Z", SilverHair)
        }
        Person.BUA -> {
            fill("M13 34 C13 20 24 19 32 13 C40 19 51 20 51 34 C54 15 44 9 32 9 C20 9 10 15 13 34 Z", BrownHair)
            drawCircle(Color(0xFFD8362A), 2.4f, Offset(32f, 23f))
            drawCircle(Colors.Lamp, 3f, Offset(13f, 41f))
            drawCircle(Colors.Lamp, 3f, Offset(51f, 41f))
        }
        Person.MAMA -> {
            fill("M13 29 C9 10 24 3 38 5 C50 5 55 16 51 29 C49 21 45 18 38 18 C30 18 22 16 17 20 C15 23 14 26 13 29 Z", BlackHair)
            // Sunglasses pushed up, even at night.
            line("M16 15 h32", Color(0xFF231848), 2f)
            drawRoundRect(Color(0xFF4F7CD6), Offset(18f, 11f), Size(12f, 8f), CornerRadius(3f))
            drawRoundRect(Color(0xFF4F7CD6), Offset(34f, 11f), Size(12f, 8f), CornerRadius(3f))
        }
        Person.GOLU -> {
            line("M32 14 C28 8 38 7 34 12", BrownHair, 2.6f)
            drawCircle(Color(0xFFFF9A8A).copy(alpha = 0.6f), 4f, Offset(20f, 40f))
            drawCircle(Color(0xFFFF9A8A).copy(alpha = 0.6f), 4f, Offset(44f, 40f))
        }
        Person.BUNTY -> {
            fill("M14 25 C13 12 22 9 32 9 C42 9 51 12 50 25 Z", Color(0xFF7A4FD0))
            line("M12 25 h40", Color(0xFF5B3AA8), 4f)
            drawRoundRect(Color(0xFFE5533D), Offset(7f, 27f), Size(9f, 15f), CornerRadius(4f))
            drawRoundRect(Color(0xFFE5533D), Offset(48f, 27f), Size(9f, 15f), CornerRadius(4f))
            line("M22 54 Q32 63 42 54", Colors.Lamp, 2.4f)
        }
        Person.PANDIT -> {
            line("M27 19 h10 M27 22.5 h10", Color(0xFFFFFFFF), 1.6f)
            line("M32 17 v8", Color(0xFFD8362A), 2.2f)
        }
    }
    val asleep = who == Person.GOLU && mood == Mood.HAPPY
    if (blink || asleep) {
        line("M22.5 33.5 h5 M36.5 33.5 h5", Ink, 2f)
    } else {
        drawCircle(Ink, 2.6f, Offset(25f, 33f))
        drawCircle(Ink, 2.6f, Offset(39f, 33f))
    }
    val brows = when (mood) {
        Mood.OK -> "M22 27 h6 M36 27 h6"
        Mood.HAPPY -> "M22 27 q3 -2 6 0 M36 27 q3 -2 6 0"
        Mood.SAD -> "M22 28 l6 -3 M36 25 l6 3"
    }
    line(brows, Ink, 2f)
    if (who == Person.DADI) {
        drawCircle(Ink, 6f, Offset(25f, 33f), style = Stroke(1.8f))
        drawCircle(Ink, 6f, Offset(39f, 33f), style = Stroke(1.8f))
        line("M31 33 h2", Ink, 1.8f)
    }
    if (who == Person.PAPA) {
        fill("M22 41 C25 37 30 38 32 40 C34 38 39 37 42 41 C38 43 35 43 32 41.5 C29 43 26 43 22 41 Z", BlackHair)
    }
    if (who == Person.PHUPHA) {
        fill("M18 40 C22 35 29 37 32 40 C35 37 42 35 46 40 C44 45 36 45 32 42 C28 45 20 45 18 40 Z", SilverHair)
    }
    if (who == Person.MAMA || who == Person.BUNTY) line("M30 49.5 h4", BlackHair, 2.4f)
    if (who == Person.GOLU && mood == Mood.SAD) {
        drawCircle(Ink, 5f, Offset(32f, 44f))
        line("M21 37 v4 M43 37 v4", Color(0xFF6FB7FF), 2.6f)
        return@at
    }
    val mouth = when (mood) {
        Mood.OK -> "M27 45.5 h10"
        Mood.HAPPY -> "M25 44 q7 6 14 0"
        Mood.SAD -> "M26 47 q6 -5 12 0"
    }
    line(mouth, Ink, 2.4f)
}

@Composable
fun Face(who: Person, mood: Mood, size: Dp, modifier: Modifier = Modifier) {
    val clock = rememberClock()
    Canvas(modifier.size(size)) {
        val ms = clock.longValue
        val beat = sin((ms / (if (mood == Mood.HAPPY) 1000f else 2800f) + who.ordinal * 0.2f) * 2 * PI).toFloat()
        at(0f, 0f, this.size.width, 64f) { drawFace(who, mood, isBlinking(who, ms), beat * if (mood == Mood.HAPPY) 1.4f else 0.6f) }
    }
}

// The things that need power

private class Paint(val body: Color, val glow: Color, val mark: Color)

private val offPaint = Paint(Colors.Ash, Colors.Stone, Colors.Dust)

/** On a yellow room. */
private val onPaint = Paint(Color(0xFF3A2A5E), Color(0xFFFFF6DA), Color(0xFFE08A00))

/** Glowing by itself on a dark screen. */
private val lampPaint = Paint(Colors.Ash, Colors.Lamp, Colors.Night)

/** Drawn in a 64 by 64 square. [ms] is how long it has been on, and 0 when it is off. */
private fun DrawScope.drawGadget(kind: Room, paint: Paint, ms: Long) {
    fun wave(period: Float) = if (ms == 0L) 0f else sin(ms / period * 2 * PI).toFloat()
    val body = paint.body
    val glow = paint.glow
    val mark = paint.mark
    when (kind) {
        Room.TV -> {
            line("M24 52 h16 M32 46 v6", body, 4f)
            drawRoundRect(body, Offset(5f, 13f), Size(54f, 34f), CornerRadius(5f))
            drawRoundRect(glow, Offset(9f, 17f), Size(46f, 26f), CornerRadius(2f))
            drawRect(mark, Offset(29f, 19f), Size(6f, 24f))
            drawCircle(mark, 3f, Offset(32f - 14 * cos(ms / 1500f * 2 * PI).toFloat(), 29f - 6 * wave(700f)))
        }
        Room.FAN -> {
            line("M32 4 v24", body, 4f)
            rotate(ms % 900 * 360f / 900f, Offset(32f, 34f)) {
                fill(
                    "M32 34 C22 24 8 26 4 32 C10 38 24 40 32 34 Z M32 34 C44 28 54 30 60 24 C60 36 46 44 32 34 Z " +
                        "M32 34 C28 46 34 56 40 60 C46 52 42 40 32 34 Z",
                    glow,
                )
            }
            drawCircle(body, 6f, Offset(32f, 34f))
        }
        Room.WIFI -> {
            line("M16 38 V16 M48 38 V16", body, 4f)
            drawRoundRect(body, Offset(7f, 36f), Size(50f, 18f), CornerRadius(6f))
            listOf(18f, 28f, 38f).forEachIndexed { i, x -> drawCircle(if (ms / 260 % 3 == i.toLong() && ms > 0) mark else glow, 3f, Offset(x, 45f)) }
            line("M28 26 q4 -4 8 0", glow, 3f)
            if (ms / 500 % 2 == 0L) line("M24 20 q8 -8 16 0", glow, 3f)
        }
        Room.BULB -> {
            line("M32 4 v6", body, 4f)
            drawRoundRect(body, Offset(25f, 10f), Size(14f, 11f), CornerRadius(3f))
            if (ms > 0) drawCircle(glow.copy(alpha = 0.16f + 0.07f * wave(2400f)), 27f, Offset(32f, 37f))
            fill("M32 20 C44 20 50 29 50 38 C50 48 42 56 32 56 C22 56 14 48 14 38 C14 29 20 20 32 20 Z", glow)
            line("M26 38 l4 5 l4 -5 l4 5", mark, 2.5f)
        }
        Room.FRIDGE -> {
            if (ms > 0) line("M6 16 v${5 + (ms / 300 % 3).toInt()} M58 30 v${4 + (ms / 260 % 3).toInt()}", glow, 2.4f)
            drawRoundRect(glow, Offset(14f, 4f), Size(36f, 54f), CornerRadius(6f))
            drawRoundRect(body, Offset(14f, 4f), Size(36f, 54f), CornerRadius(6f), style = Stroke(4f))
            line("M14 24 h36 M22 12 v6 M22 31 v10 M20 60 v2 M44 60 v2", body, 4f)
        }
        Room.AC -> {
            drawRoundRect(body, Offset(4f, 10f), Size(56f, 24f), CornerRadius(6f))
            drawRoundRect(glow, Offset(8f, 14f), Size(48f, 9f), CornerRadius(3f))
            line("M12 29 h40", mark, 2.5f)
            // Whole numbers only, because each new path text is kept in memory.
            val blow = (3.4f * wave(900f)).toInt()
            if (ms > 0) for (x in listOf(16, 32, 48)) line("M$x 40 q${-blow} 5 0 9 q$blow 4 0 8", glow, 2.6f)
        }
        Room.MIXER -> {
            drawRoundRect(body, Offset(16f, 40f), Size(32f, 18f), CornerRadius(5f))
            drawCircle(mark, 4f, Offset(32f, 49f))
            at(wave(90f) * 0.8f, 0f, 1f, 1f) {
                fill("M14 10 H50 L45 40 H19 Z", glow)
                fill("M17.5 ${27 + (2.5f * wave(300f)).toInt()} H46.5 L45 40 H19 Z", mark)
                drawRoundRect(body, Offset(12f, 5f), Size(40f, 6f), CornerRadius(3f))
                line("M50 15 h6 v14 h-8", body, 3f)
            }
        }
        Room.PHONE -> {
            drawRoundRect(body, Offset(18f, 4f), Size(28f, 48f), CornerRadius(6f))
            drawRoundRect(glow, Offset(21f, 9f), Size(22f, 36f), CornerRadius(2f))
            val full = if (ms == 0L) 5f else 6f + ms / 40 % 26
            drawRect(mark, Offset(24f, 42f - full), Size(16f, full))
            line("M32 53 v5 h14", body, 3f)
        }
        Room.CRADLE -> rotate(7 * wave(2200f), Offset(32f, 10f)) {
            line("M32 4 v6 M32 10 L12 34 M32 10 L52 34", body, 3f)
            fill("M8 32 H56 C56 48 46 56 32 56 C18 56 8 48 8 32 Z", glow)
            line("M8 33 h48", body, 4f)
            fill("M34 37 C24 38 24 52 35 52 C38 52 40 51 41 49 C34 50 30 43 34 37 Z", mark)
        }
        Room.DJ -> {
            drawRoundRect(body, Offset(12f, 3f), Size(40f, 58f), CornerRadius(6f))
            val thump = 1.6f * wave(480f)
            drawCircle(glow, 7f + thump * 0.6f, Offset(32f, 17f))
            drawCircle(glow, 13f + thump, Offset(32f, 42f))
            drawCircle(mark, 5f + thump, Offset(32f, 42f))
            if (ms > 0) line("M6 20 q-3 8 0 16 M58 20 q3 8 0 16", glow, 2.4f)
        }
        Room.MIC -> {
            line("M32 60 V34 M20 60 h24", body, 4f)
            drawRoundRect(glow, Offset(23f, 5f), Size(18f, 30f), CornerRadius(9f))
            line("M25 16 h14 M25 22 h14", mark, 2f)
            line("M17 24 C17 44 47 44 47 24", body, 3f)
            if (ms > 0 && ms / 400 % 2 == 0L) line("M12 12 q-4 7 0 14 M52 12 q4 7 0 14", glow, 2.6f)
        }
    }
}

@Composable
fun Gadget(kind: Room, on: Boolean, size: Dp, modifier: Modifier = Modifier, lamp: Boolean = false) {
    val clock = if (on) rememberClock() else null
    Canvas(modifier.size(size)) {
        at(0f, 0f, this.size.width, 64f) { drawGadget(kind, if (!on) offPaint else if (lamp) lampPaint else onPaint, clock?.longValue ?: 0L) }
    }
}

/** A lit or dark bulb, for ratings. */
@Composable
fun Bulb(lit: Boolean, size: Dp, modifier: Modifier = Modifier) = Gadget(Room.BULB, lit, size, modifier, lamp = true)

// Small icons

@Composable
private fun Icon(size: Dp, units: Float, draw: DrawScope.() -> Unit) =
    Canvas(Modifier.size(size)) { at(0f, 0f, this.size.width, units) { draw() } }

@Composable
fun BackArrow(size: Dp) = Icon(size, 256f) { line("M160 48L80 128L160 208", Colors.Chalk, 24f) }

@Composable
fun NextArrow(size: Dp) = Icon(size, 256f) { line("M96 48L176 128L96 208", Colors.Chalk, 24f) }

@Composable
fun Cross(size: Dp, color: Color = Colors.Chalk) = Icon(size, 256f) { line("M56 56L200 200M200 56L56 200", color, 26f) }

@Composable
fun PauseIcon(size: Dp) = Icon(size, 18f) { line("M5 3v12M13 3v12", Colors.Chalk, 4f) }

@Composable
fun UndoIcon(size: Dp) = Icon(size, 24f) { line("M8 4 L3 9l5 5M3 9h11c3.3 0 6 2.7 6 6c0 3.3 -2.7 6 -6 6h-4", Colors.Chalk, 2.6f) }

@Composable
fun IdeaIcon(size: Dp) = Icon(size, 24f) {
    line("M9 19h6M10 22h4M8 16v-1.3C6 13.2 5 11.2 5 9C5 5.1 8.1 2 12 2C15.9 2 19 5.1 19 9C19 11.2 18 13.2 16 14.7V16Z", Colors.Lamp, 2.2f)
}

@Composable
fun SpeakerIcon(size: Dp) = Icon(size, 24f) {
    fill("M3 9h4l6-5v16l-6-5H3z", Colors.Chalk)
    line("M16 9q3 3 0 6M19 6q6 6 0 12", Colors.Lamp, 2.5f)
}

@Composable
fun SettingsIcon(size: Dp) = Icon(size, 24f) {
    line("M4 7h8M18 7h2M4 17h2M12 17h8", Colors.Chalk, 2.6f)
    drawCircle(Colors.Lamp, 2.6f, Offset(15f, 7f), style = Stroke(2.6f))
    drawCircle(Colors.Lamp, 2.6f, Offset(9f, 17f), style = Stroke(2.6f))
}

@Composable
fun AdIcon(size: Dp, color: Color) = Icon(size, 24f) {
    drawRoundRect(color, Offset(2f, 4f), Size(20f, 13f), CornerRadius(2f), style = Stroke(2.2f))
    fill("M10 7.5l5 3l-5 3z", color)
    line("M4 21h16", color, 2.2f)
}

@Composable
fun ArrowIcon(size: Dp) = Icon(size, 24f) { line("M4 12h16M14 6l6 6l-6 6", Colors.Lamp, 2.4f) }

@Composable
fun Bolt(size: Dp, color: Color) = Icon(size, 16f) { fill("M9 0 L2 9h5l-1 7 8-10H9z", color) }

@Composable
fun Heart(size: Dp, modifier: Modifier = Modifier, color: Color = Colors.Coral, filled: Boolean = true) =
    Canvas(modifier.size(size)) {
        at(0f, 0f, this.size.width, 24f) {
            val heart = "M12 21s-8.5-5.2-9.8-10.5C1.2 6.5 4 4 7 4c2 0 3.8 1 5 2.8C13.2 5 15 4 17 4c3 0 5.8 2.5 4.8 6.5C20.5 15.8 12 21 12 21z"
            if (filled) fill(heart, color)
            line(heart, color, 2f)
        }
    }

@Composable
fun GameIcon(size: Dp, color: Color) = Icon(size, 24f) {
    fill("M7 6 H17 C21 6 22.5 11 22.5 15 C22.5 19 19 19.5 17 16.5 L16 15 H8 L7 16.5 C5 19.5 1.5 19 1.5 15 C1.5 11 3 6 7 6 Z", color)
    line("M8 8.5 v4 M6 10.5 h4", Colors.Lamp, 1.6f)
    drawCircle(Colors.Lamp, 1.3f, Offset(15f, 12f))
    drawCircle(Colors.Lamp, 1.3f, Offset(18f, 9.4f))
}

/** The inverter with its battery. [use] of [limit] lights are on, and too much turns them red. */
@Composable
fun InverterBox(use: Int, limit: Int, modifier: Modifier = Modifier) = Canvas(modifier.size(300.dp, 116.dp)) {
    at(0f, 0f, size.width, 300f) {
        val color = if (use > limit) Colors.Coral else Colors.Lamp
        drawRoundRect(Color(0xFF0B0818), Offset(24f, 106f), Size(252f, 10f), CornerRadius(5f))
        drawRoundRect(Colors.Stone, Offset(8f, 8f), Size(284f, 100f), CornerRadius(18f))
        drawRoundRect(Colors.Dust, Offset(8f, 8f), Size(284f, 100f), CornerRadius(18f), style = Stroke(4f))
        drawRoundRect(Colors.Night, Offset(26f, 24f), Size(68f, 68f), CornerRadius(12f))
        at(40f, 36f, 44f, 16f) { fill("M9 0 L2 9h5l-1 7 8-10H9z", color) }
        val wide = (170f - (limit - 1) * 6) / limit
        for (step in 0 until limit) {
            drawRoundRect(if (step < use) color else Colors.Night, Offset(108f + step * (wide + 6), 34f), Size(wide, 48f), CornerRadius(6f))
        }
    }
}

@Composable
fun PlayIcon(size: Dp, color: Color) = Icon(size, 24f) { fill("M6 4 C6 2.5 7.5 1.8 8.8 2.6 L20.5 10.4 C21.7 11.2 21.7 12.8 20.5 13.6 L8.8 21.4 C7.5 22.2 6 21.5 6 20 Z", color) }

/** Marks the things that wake a baby. */
@Composable
fun LoudIcon(size: Dp, color: Color) = Icon(size, 24f) {
    line("M9 18 V6 L19 4 V16", color, 2.6f)
    drawCircle(color, 3.4f, Offset(6.5f, 18f))
    drawCircle(color, 3.4f, Offset(16.5f, 16f))
}

/** A bag or a wedding gift, for guests at the door. */
fun DrawScope.drawLuggage(gift: Boolean, color: Color) {
    if (gift) {
        drawRoundRect(color, Offset(4f, 12f), Size(56f, 36f), CornerRadius(4f))
        line("M32 12 v36 M4 28 h56", Colors.Lamp, 5f)
        line("M32 12 C20 0 14 10 32 12 C50 10 44 0 32 12", Colors.Lamp, 3.4f)
    } else {
        line("M24 14 V7 h16 v7", Colors.Night, 3.4f)
        drawRoundRect(color, Offset(2f, 13f), Size(60f, 35f), CornerRadius(7f))
        line("M14 14 v33 M50 14 v33", Colors.Night.copy(alpha = 0.35f), 4f)
    }
}
