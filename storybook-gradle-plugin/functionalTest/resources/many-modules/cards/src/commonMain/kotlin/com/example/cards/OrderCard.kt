package com.example.cards

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import com.javiersc.storybook.StoryComponent

sealed interface Status {
    data class Paid(val amount: Int = 3) : Status
}

internal data object Lost : Status

@StoryComponent
@Composable
fun OrderCard(status: Status) {
    BasicText("$status")
}

@StoryComponent
@Composable
internal fun Hidden() {
    OrderCard(Lost)
}
