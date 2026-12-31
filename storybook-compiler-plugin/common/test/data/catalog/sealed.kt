// FILE: Composable.kt
package androidx.compose.runtime

@Target(AnnotationTarget.FUNCTION, AnnotationTarget.TYPE, AnnotationTarget.PROPERTY_GETTER)
annotation class Composable

// FILE: Status.kt
package com.example

sealed interface Status {
    data object Empty : Status

    data class Paid(val amount: Int = 3, val note: String, val parent: Status) : Status

    /** Only its cases can be built. */
    sealed interface Late : Status {
        data class Days(val count: Int = 7) : Late

        data object Empty : Late
    }

    abstract class Unfinished : Status

    class Closed private constructor() : Status

    private class Secret : Status
}

internal data object Internal : Status

// FILE: Card.kt
package com.example

import androidx.compose.runtime.Composable
import com.javiersc.storybook.StoryComponent

@StoryComponent
@Composable
fun Card(status: Status) = Unit

// FILE: box.kt
fun box(): String = "OK"
