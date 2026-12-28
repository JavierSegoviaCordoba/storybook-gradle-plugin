package com.example.inputs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.javiersc.storybook.StoryComponent
import com.javiersc.storybook.StoryValue

@StoryComponent
@Composable
fun Button(
    @StoryValue("Save order") text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        Modifier.padding(16.dp)
            .clip(RoundedCornerShape(50))
            .background(if (enabled) Color(0xFF3B5BDB) else Color(0xFFADB5BD))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        BasicText(text, style = TextStyle(color = Color.White))
    }
}
