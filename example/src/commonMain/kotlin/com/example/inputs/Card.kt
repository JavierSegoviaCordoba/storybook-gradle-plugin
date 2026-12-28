package com.example.inputs

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import com.javiersc.storybook.StoryComponent

enum class CardTone {
    Neutral,
    Warning,
}

@StoryComponent
@Composable
fun Card(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tone: CardTone = CardTone.Neutral,
    borderColor: Color = Color.Gray,
    onOpen: ((String) -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val color = if (tone == CardTone.Warning) Color(0xFFE8590C) else borderColor
    Column(modifier.padding(16.dp).border(2.dp, color).padding(16.dp)) {
        Row {
            Image(rememberVectorPainter(icon), contentDescription = null)
            BasicText(title, Modifier.padding(start = 8.dp))
        }
        subtitle?.let { BasicText(it) }
        content()
    }
}
