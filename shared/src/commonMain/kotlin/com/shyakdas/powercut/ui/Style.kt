package com.shyakdas.powercut.ui

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LongState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.shyakdas.powercut.resources.Res
import com.shyakdas.powercut.resources.baloo2_bold
import com.shyakdas.powercut.resources.baloo2_medium
import com.shyakdas.powercut.resources.baloo2_semibold
import kotlinx.coroutines.currentCoroutineContext
import org.jetbrains.compose.resources.Font

object Colors {
    val Night = Color(0xFF181818)
    val Card = Color(0xFF272727)
    val Slate = Color(0xFF313131)
    val Stone = Color(0xFF454542)
    val Dust = Color(0xFF5C5C58)
    val Ash = Color(0xFF8A8A85)
    val Soft = Color(0xFFD4D4D0)
    val Chalk = Color(0xFFF7F7F5)
    val Lamp = Color(0xFFEABC53)
    val LampDark = Color(0xFF9A7420)
    val Cream = Color(0xFFF7E4BA)
    val Coral = Color(0xFFE5705A)
    val CoralDark = Color(0xFF9A4535)
    val CoralText = Color(0xFFF09A88)
}

@Composable
private fun baloo() = FontFamily(
    Font(Res.font.baloo2_medium, FontWeight.Medium),
    Font(Res.font.baloo2_semibold, FontWeight.SemiBold),
    Font(Res.font.baloo2_bold, FontWeight.Bold),
)

@Composable
fun Label(
    text: String,
    size: Int,
    line: Int,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Medium,
    color: Color = Colors.Chalk,
    align: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = TextStyle(
            color = color,
            fontSize = size.sp,
            lineHeight = line.sp,
            fontWeight = weight,
            fontFamily = baloo(),
            textAlign = align,
        ),
        maxLines = maxLines,
    )
}

/** The clock value once motion is over, or when the player turned animations off on their phone. */
const val SETTLED = 3_600_000L

/**
 * Milliseconds since [key] last changed. Read it inside a draw or graphicsLayer block so only that part redraws.
 * [always] keeps running even with animations off, for motion that is part of the game itself.
 */
@Composable
fun rememberClock(key: Any? = Unit, always: Boolean = false): LongState {
    val clock = remember(key) { mutableLongStateOf(0L) }
    LaunchedEffect(key) {
        if (!always && currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f) {
            clock.longValue = SETTLED
            return@LaunchedEffect
        }
        val start = withFrameMillis { it }
        while (true) withFrameMillis { clock.longValue = it - start }
    }
    return clock
}

/** A straight mix between key frames of position and value. */
fun keyframes(position: Float, vararg frames: Pair<Float, Float>): Float {
    if (position <= frames.first().first) return frames.first().second
    for (i in 1 until frames.size) {
        val (end, to) = frames[i]
        if (position <= end) {
            val (begin, from) = frames[i - 1]
            return from + (to - from) * easeOut((position - begin) / (end - begin))
        }
    }
    return frames.last().second
}

private fun easeOut(t: Float) = 1f - (1f - t) * (1f - t)

/** Grows and shrinks softly, to show what to tap next. */
@Composable
fun Modifier.beat(active: Boolean = true): Modifier {
    if (!active) return this
    val clock = rememberClock()
    return graphicsLayer {
        val moving = clock.longValue < SETTLED
        val size = if (moving) keyframes(clock.longValue % 1600 / 1600f, 0f to 1f, 0.5f to 1.04f, 1f to 1f) else 1f
        scaleX = size
        scaleY = size
    }
}

/** A quick shake each time [key] goes up. Zero stays still. */
@Composable
fun Modifier.shake(key: Int): Modifier {
    if (key == 0) return this
    val clock = rememberClock(key)
    return graphicsLayer {
        translationX = density * keyframes(clock.longValue / 300f, 0f to 0f, 0.2f to -7f, 0.45f to 6f, 0.7f to -3f, 1f to 0f)
    }
}

/** An unhappy head tilt. */
@Composable
fun Modifier.sulk(upset: Boolean): Modifier {
    if (!upset) return this
    val clock = rememberClock()
    return graphicsLayer { rotationZ = keyframes(clock.longValue / 500f, 0f to 0f, 0.25f to -9f, 0.6f to 7f, 1f to 0f) }
}

/** Fills from here to the top and sides of any phone, behind the status bar too. */
fun Modifier.floodUp(color: Color): Modifier =
    drawBehind { drawRect(color, Offset(-size.width * 2, -size.height), Size(size.width * 5, size.height * 2)) }

/** Fills from here to the bottom and sides of any phone. */
fun Modifier.floodDown(color: Color): Modifier =
    drawBehind { drawRect(color, Offset(-size.width * 2, 0f), Size(size.width * 5, size.height * 2)) }

/** Jumps out a little when it appears, or when [key] changes. */
@Composable
fun Modifier.pop(key: Any? = Unit, delay: Long = 0, length: Float = 300f): Modifier {
    val clock = rememberClock(key)
    return graphicsLayer {
        val size = keyframes((clock.longValue - delay) / length, 0f to 0.8f, 0.55f to 1.14f, 1f to 1f)
        scaleX = size
        scaleY = size
    }
}

/** Slides up and fades in. */
@Composable
fun Modifier.rise(delay: Long = 0, distance: Float = 24f, length: Float = 500f): Modifier {
    val clock = rememberClock()
    return graphicsLayer {
        val p = keyframes((clock.longValue - delay) / length, 0f to 0f, 1f to 1f)
        alpha = p
        translationY = (1 - p) * distance * density
    }
}
