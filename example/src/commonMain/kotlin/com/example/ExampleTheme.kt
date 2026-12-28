package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.javiersc.storybook.StoryTheme

enum class Mode {
    Light,
    Dark,
}

@StoryTheme
@Composable
fun ExampleTheme(mode: Mode = Mode.Light, content: @Composable () -> Unit) {
    val background = if (mode == Mode.Dark) Color(0xFF1A1B1E) else Color.White
    Box(Modifier.fillMaxSize().background(background)) { content() }
}
