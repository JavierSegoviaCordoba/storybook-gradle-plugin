package com.example

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.javiersc.storybook.StoryTheme

object OrdersTheme {
    val color: Colors
        @Composable get() = Colors()
}

class Colors {
    val primary: Color = Color.Blue
    val `in`: Dp = 4.dp
}

@StoryTheme
@Composable
fun OrdersTheme(isDark: Boolean = false, content: @Composable () -> Unit) {
    content()
}
