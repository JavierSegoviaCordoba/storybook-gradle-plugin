// MODULE: library
// FILE: Composable.kt
package androidx.compose.runtime

@Target(AnnotationTarget.FUNCTION, AnnotationTarget.TYPE, AnnotationTarget.PROPERTY_GETTER)
annotation class Composable

// FILE: Guests.kt
package com.example

class Guests

fun sampleGuests(): Guests = Guests()

sealed interface Status {
    data class Paid(val amount: Int = 3) : Status
}

// MODULE: main(library)
// FILE: Card.kt
package com.example

import androidx.compose.runtime.Composable
import com.javiersc.storybook.StoryComponent
import com.javiersc.storybook.StoryValue

@StoryComponent
@Composable
fun Card(@StoryValue(from = "sampleGuests") guests: Guests, status: Status) = Unit

// FILE: box.kt
fun box(): String = "OK"
