package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.javiersc.storybook.StoryScreen
import com.javiersc.storybook.StoryValue

/** A whole screen, whose header comes from a function. */
@StoryScreen
@Composable
fun Home(@StoryValue(from = "greeting") header: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(Color(0xFFE2E8F0))) { header() }
}

@Composable
internal fun greeting() {
    BasicText("Hello, John Doe")
}
