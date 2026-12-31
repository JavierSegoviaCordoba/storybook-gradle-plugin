// FILE: Composable.kt
package androidx.compose.runtime

@Target(AnnotationTarget.FUNCTION, AnnotationTarget.TYPE, AnnotationTarget.PROPERTY_GETTER)
annotation class Composable

// FILE: ImageVector.kt
package androidx.compose.ui.graphics.vector

class ImageVector

// FILE: Painter.kt
package androidx.compose.ui.graphics.painter

abstract class Painter

// FILE: Icons.kt
package com.example

import androidx.compose.ui.graphics.vector.ImageVector

object Icons {
    val bell = ImageVector()
    val up = ImageVector()
    val down = ImageVector()
}

// FILE: TopBar.kt
package com.example

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.javiersc.storybook.StoryComponent

@Composable
fun Icon(icon: ImageVector) = Unit

@StoryComponent
@Composable
fun TopBar(title: String, icon: ImageVector?, actions: @Composable () -> Unit) = Unit

// FILE: Home.kt
package com.example

import androidx.compose.runtime.Composable

fun nameOf(icon: Any): String = "$icon"

@Composable
fun Home(isOpen: Boolean) {
    // The icon of the content is not of `actions`, nor the one that a text comes from
    TopBar(nameOf(Icons.bell), if (isOpen) Icons.up else Icons.down) { Icon(Icons.bell) }
    TopBar("Orders", null) {}
    TopBar("Orders", Icons.up.also { Icon(Icons.bell) }) {}
    TopBar(
        title = "Orders",
        icon = run { Icons.bell },
        actions = { TopBar("Inside", Icons.up) {} },
    )
}

// FILE: box.kt
fun box(): String = "OK"
