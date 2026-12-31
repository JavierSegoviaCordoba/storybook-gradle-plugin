package com.javiersc.storybook.gradle.internal

import groovy.json.JsonOutput

/** The settings of every story, with what is chosen in the top bar. */
internal fun previewJs(docs: Boolean, theme: StorybookTheme?): String {
    val parameters: List<StorybookParameter> = theme?.parameters.orEmpty()
    val globals: Map<String, Any> = parameters.associate { parameter ->
        val items: List<String> =
            if (parameter.type == "boolean") listOf("false", "true") else parameter.options
        "theme_${parameter.name}" to
            mapOf(
                "toolbar" to
                    mapOf("title" to parameter.name, "items" to items, "dynamicTitle" to true)
            )
    }
    val initial: Map<String, String> = parameters.associate { "theme_${it.name}" to it.value }
    val preview: Map<String, Any> = buildMap {
        if (docs) put("tags", listOf("autodocs"))
        put("globalTypes", globals)
        put("initialGlobals", initial)
        // The canvas fills the area, and leaves the room itself.
        // What is saved from the controls would go to files that the next build writes again
        put(
            "parameters",
            mapOf("layout" to "fullscreen", "controls" to mapOf("disableSaveFromUI" to true)),
        )
    }
    return "export default ${JsonOutput.toJson(preview)};"
}
