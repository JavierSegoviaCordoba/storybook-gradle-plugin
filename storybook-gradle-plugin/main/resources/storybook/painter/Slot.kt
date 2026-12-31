package com.javiersc.storybook.painter

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf

/** Stands for the content that the component receives. */
@Composable
internal fun Slot(name: String) {
    when (val chosen: String = LocalValues.current[name].orEmpty()) {
        "" -> Placeholder(LocalValues.current.told(name))
        "-" -> Unit
        // With its own defaults, not with what was chosen for the component around it
        else ->
            LocalValues.current.inside(name).let { values ->
                CompositionLocalProvider(LocalValues provides values) {
                    Story(chosen, values)
                }
            }
    }
}

/** The values of what is in the slot [name], whose path its callbacks are told with. */
private fun Map<String, String>.inside(name: String): Map<String, String> {
    val prefix = "$name-"
    val own: Map<String, String> =
        filterKeys { it.startsWith(prefix) }.mapKeys { it.key.removePrefix(prefix) }
    return own + ("storybook.path" to told(prefix))
}

internal val LocalValues = compositionLocalOf<Map<String, String>> { emptyMap() }

/** [name] with the path of the slot that its component is in. */
internal fun Map<String, String>.told(name: String): String =
    get("storybook.path").orEmpty() + name
