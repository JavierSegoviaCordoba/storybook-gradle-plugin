// FILE: Composable.kt
package androidx.compose.runtime

@Target(AnnotationTarget.FUNCTION, AnnotationTarget.TYPE, AnnotationTarget.PROPERTY_GETTER)
annotation class Composable

// FILE: Switch.kt
package com.example

import androidx.compose.runtime.Composable
import com.javiersc.storybook.StoryComponent

/**
 * A switch that is fun to use.
 *
 * @param checked whether it is on
 */
// A comment that is not of the documentation
@StoryComponent
@Composable
fun Switch(
    checked: Boolean = true,
    label: String = "Line 1\nLine \"2\" of \$5",
    onCheckedChange: (Boolean) -> Unit,
    onLabelChange: (Int) -> Unit,
) = Unit

@StoryComponent
@Composable
fun `in`(`class`: String, sizes: `Odd name`) = Unit

enum class `Odd name` { `Very big`, Small }

// FILE: box.kt
fun box(): String = "OK"
