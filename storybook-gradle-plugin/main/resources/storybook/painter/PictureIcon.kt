package com.javiersc.storybook.painter

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * The icon `image` of Lucide (https://lucide.dev, ISC license) in the middle, when there is room.
 * Its drawing is of 24 by 24.
 */
internal fun DrawScope.pictureIcon(color: Color) {
    val side: Float = 24.dp.toPx()
    if (size.height < side) return
    val stroke = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    withTransform({
        translate(center.x - side / 2, center.y - side / 2)
        scale(side / 24f, side / 24f, pivot = Offset.Zero)
    }) {
        drawRoundRect(color, Offset(3f, 3f), Size(18f, 18f), CornerRadius(2f), style = stroke)
        drawCircle(color, radius = 2f, center = Offset(9f, 9f), style = stroke)
        drawPath(mountain, color, style = stroke)
    }
}

// Lazy: a `Path` can't be created before the drawing engine is loaded
private val mountain: Path by lazy {
    PathParser().parsePathString("m21 15-3.086-3.086a2 2 0 0 0-2.828 0L6 21").toPath()
}
