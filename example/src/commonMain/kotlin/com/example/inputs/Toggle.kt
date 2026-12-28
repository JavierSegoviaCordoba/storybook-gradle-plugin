package com.example.inputs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.javiersc.storybook.StoryComponent

/**
 * A switch between two states.
 *
 * The colour shows whether it is on.
 *
 * @param checked whether it is on
 */
@StoryComponent
@Composable
fun Toggle(checked: Boolean = false, onCheckedChange: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        Modifier.shadow(12.dp, shape)
            .background(if (checked) Color(0xFFFFD43B) else Color.White, shape)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        BasicText(if (checked) "On" else "Off")
    }
}
