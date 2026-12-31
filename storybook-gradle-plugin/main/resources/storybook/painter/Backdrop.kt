package com.javiersc.storybook.painter

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * The background and the grid chosen in Storybook: the canvas is opaque, so what Storybook paints
 * behind it would not be seen.
 */
internal fun Modifier.backdrop(values: Map<String, String>): Modifier =
    fillMaxSize().drawBehind {
        val chosen: String? = values["storybook.background"]?.removePrefix("#")
        if (chosen != null) drawRect(Color(0xFF000000 or chosen.toLong(16)))
        if (values["storybook.grid"] != "true") return@drawBehind
        val cell: Float = 20.dp.toPx()
        fun line(index: Int): Color = Color(0x80808080).copy(alpha = if (index % 5 == 0) 0.5f else 0.2f)
        for (index in 0..(size.width / cell).toInt()) {
            drawLine(line(index), Offset(index * cell, 0f), Offset(index * cell, size.height))
        }
        for (index in 0..(size.height / cell).toInt()) {
            drawLine(line(index), Offset(0f, index * cell), Offset(size.width, index * cell))
        }
    }
