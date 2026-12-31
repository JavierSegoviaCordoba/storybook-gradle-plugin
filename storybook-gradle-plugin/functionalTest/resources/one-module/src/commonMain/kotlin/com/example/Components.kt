package com.example

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import com.javiersc.storybook.StoryComponent
import com.javiersc.storybook.StoryScreen
import com.javiersc.storybook.StoryValue

/**
 * An order that is fun to read.
 *
 * @param title what was ordered
 */
@StoryComponent(group = "Cards", id = "order-card")
@Composable
fun OrderCard(
    title: String = "Line 1\nLine \"2\" of \$5",
    status: Status = Status.Pending,
    icon: ImageVector = Icons.bell,
    photo: Painter? = null,
    @StoryValue(from = "sampleGuests") guests: Guests,
    checked: Boolean = true,
    onCheckedChange: (Boolean) -> Unit = {},
    footer: @Composable () -> Unit = {},
) {
    Column {
        BasicText("$title $status ${icon.name} $checked ${guests.names}")
        photo?.let { Image(it, null) }
        footer()
    }
}

@StoryComponent
@Composable
fun `in`(`class`: String, `very odd`: List<Size>) {
    BasicText("$`class` $`very odd`")
}

@StoryScreen
@Composable
internal fun Home() {
    OrderCard(icon = Icons.`arrow back`, guests = sampleGuests()) {
        `in`(Icons.bell.name, emptyList())
    }
}
