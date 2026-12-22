package com.shyakdas.powercut.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

class ButtonLook(val face: Color, val lip: Color, val text: Color)

object Looks {
    val Main = ButtonLook(Colors.Lamp, Colors.LampDark, Colors.Night)
    val Quiet = ButtonLook(Colors.Stone, Colors.Card, Colors.Chalk)
    val Love = ButtonLook(Colors.Coral, Colors.CoralDark, Colors.Night)
    val Waiting = ButtonLook(Colors.Slate, Colors.Card, Colors.Ash)
}

/** The thick game button. The face sinks into its lip when pressed. Always give it a width. */
@Composable
fun ChunkyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    look: ButtonLook = Looks.Main,
    height: Dp = 56.dp,
    lip: Dp = 5.dp,
    enabled: Boolean = true,
    description: String? = null,
    shines: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val touches = remember { MutableInteractionSource() }
    val pressed by touches.collectIsPressedAsState()
    val focused by touches.collectIsFocusedAsState()
    val sink by animateDpAsState(if (pressed) lip - 1.dp else 0.dp, tween(70))
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .height(height + lip)
            .clickable(touches, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { if (description != null) contentDescription = description },
    ) {
        Box(Modifier.padding(top = lip).fillMaxWidth().height(height).background(look.lip, shape))
        Row(
            Modifier
                .offset(y = sink)
                .fillMaxWidth()
                .height(height)
                .clip(shape)
                .background(look.face)
                .then(if (shines) Modifier.shine() else Modifier)
                .then(if (focused) Modifier.border(3.dp, Colors.Chalk, shape) else Modifier),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
fun TextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    look: ButtonLook = Looks.Main,
    height: Dp = 56.dp,
    size: Int = 18,
    enabled: Boolean = true,
    shines: Boolean = false,
) = ChunkyButton(onClick, modifier, look, height, enabled = enabled, shines = shines) {
    Label(text, size, size + 8, weight = FontWeight.Bold, color = look.text, maxLines = 1)
}

/** A square button with only an icon. [description] says what it does. */
@Composable
fun IconButton(description: String, onClick: () -> Unit, size: Dp = 48.dp, content: @Composable () -> Unit) =
    ChunkyButton(onClick, Modifier.width(size), Looks.Quiet, size, lip = 4.dp, description = description) { content() }

@Composable
fun BackButton(onClick: () -> Unit) = IconButton("Back", onClick) { BackArrow(22.dp) }

/** A button that is only words. */
@Composable
fun PlainButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = Colors.Lamp, height: Dp = 48.dp) =
    Box(modifier.height(height).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Label(text, 16, 24, weight = FontWeight.SemiBold, color = color)
    }
