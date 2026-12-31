// FILE: Composable.kt
package androidx.compose.runtime

@Target(AnnotationTarget.FUNCTION, AnnotationTarget.TYPE, AnnotationTarget.PROPERTY_GETTER)
annotation class Composable

// FILE: Wrong.kt
package com.example

import androidx.compose.runtime.Composable
import com.javiersc.storybook.StoryComponent
import com.javiersc.storybook.StoryTheme
import com.javiersc.storybook.StoryValue

class Scope

object Cards {
    @StoryComponent
    @Composable
    fun Nested() = Unit
}

@StoryComponent
@Composable
private fun Hidden() = Unit

@StoryComponent
@Composable
fun Scope.Received() = Unit

@StoryComponent
fun notComposable() = Unit

@StoryComponent
@Composable
fun Provided(@StoryValue(from = "missing") value: Scope) = Unit

@StoryComponent
@Composable
fun Unknown(value: Scope) = Unit

@StoryTheme
@Composable
fun Theme(isDark: Boolean) = Unit

// FILE: box.kt
fun box(): String = "OK"
