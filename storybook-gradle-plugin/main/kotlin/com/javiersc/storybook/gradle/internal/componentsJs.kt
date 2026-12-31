package com.javiersc.storybook.gradle.internal

import groovy.json.JsonOutput

/** Every component that can stand in a slot, by the folder it has in the sidebar. */
internal fun componentsJs(
    stories: List<StorybookStory>,
    prefix: String,
    assets: List<StorybookAsset> = emptyList(),
): String {
    val components: List<Map<String, Any>> =
        stories
            .filterNot { it.isScreen }
            .sortedWith(compareBy({ it.folder(prefix) }, { it.shownName }))
            .map { story ->
                mapOf(
                    "key" to story.urlKey,
                    "id" to story.urlKey,
                    "name" to story.shownName,
                    "call" to story.call,
                    "changes" to story.changes(),
                    "group" to story.folder(prefix),
                    "controls" to
                        story.parameters.mapNotNull { parameter ->
                            val used: Map<String, Int> = story.used(parameter, assets)
                            control(parameter)?.let {
                                if (used.isEmpty()) it else it + ("used" to used)
                            }
                        },
                )
            }
    return "export const COMPONENTS = ${JsonOutput.toJson(components)};\n"
}

internal fun assetsJs(assets: List<StorybookAsset>): String =
    "export const ASSETS = " +
        JsonOutput.toJson(
            assets.map {
                mapOf(
                    "key" to it.key,
                    "name" to it.name,
                    "type" to it.type,
                    "written" to it.written,
                )
            }
        ) +
        ";\n"

/** How [parameter] is set inside a slot, or null when there is nothing to choose. */
private fun control(parameter: StorybookParameter): Map<String, Any>? {
    val options: List<List<String>> =
        when {
            parameter.type == "enum" || parameter.type == "sealed" ->
                parameter.options.map { listOf(it, it) }
            parameter.type == "sample" && parameter.nullable && !parameter.isSlot ->
                listOf(listOf("", "(sample)"), listOf("-", "(none)"))
            else -> emptyList()
        }
    val type: String =
        when {
            parameter.isSlot -> "slot"
            parameter.type == "string?" -> "string"
            else -> parameter.type
        }
    val shown: Boolean = type != "action" && (type != "sample" || options.isNotEmpty())
    val control: Map<String, Any> =
        mapOf(
            "name" to parameter.name,
            "type" to type,
            "value" to parameter.value,
            "nullable" to parameter.nullable,
        )
    if (!shown) return null
    val cases: Map<String, Any> =
        parameter.cases.associate { case -> case.name to case.fields.mapNotNull(::control) }
    val complete: Map<String, Any> = control + ("cases" to cases)
    return if (options.isEmpty()) complete else complete + ("options" to options)
}
