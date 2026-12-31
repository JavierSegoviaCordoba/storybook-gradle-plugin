package com.javiersc.storybook.painter

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

@Composable
internal fun Placeholder(path: String) {
    // A mid grey is read on a light theme and on a dark one
    val grey = Color(0xFF8A8A8A)
    var bounds: Rect by remember { mutableStateOf(Rect.Zero) }
    val density: Float = LocalDensity.current.density
    Box(
        Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
            .onGloballyPositioned { bounds = it.boundsInRoot() }
            .pointerHoverIcon(PointerIcon.Hand)
            // Its corner in the pixels of the page, where the menu opens
            .clickable { tellSlot(path, bounds.right / density, bounds.bottom / density) }
            .drawBehind {
                val width: Float = 1.5.dp.toPx()
                val dashes = floatArrayOf(5.dp.toPx(), 4.dp.toPx())
                drawRoundRect(
                    grey,
                    cornerRadius = CornerRadius(8.dp.toPx()),
                    style = Stroke(width, pathEffect = PathEffect.dashPathEffect(dashes)),
                )
                pictureIcon(grey)
            }
    )
}
