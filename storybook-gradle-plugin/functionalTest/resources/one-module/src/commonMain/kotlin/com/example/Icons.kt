package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

object Icons {
    val bell: ImageVector
        get() = iconOf("bell")

    val `arrow back`: ImageVector
        get() = iconOf("back")

    val portrait: Painter
        get() = ColorPainter(Color.Red)
}

private fun iconOf(name: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).build()
