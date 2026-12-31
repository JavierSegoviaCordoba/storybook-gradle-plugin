package com.javiersc.storybook.gradle.internal

internal fun StorybookParameter.typedValue(): Any =
    when (type) {
        "boolean" -> value.toBoolean()
        "int" -> value.toInt()
        "float",
        "double" -> value.toDouble()
        else -> value
    }

/** A field of a case of a sealed type, under the key of its control. */
internal class Edited(val key: String, val case: String, val field: StorybookParameter)

internal fun StorybookParameter.edited(): List<Edited> = cases.flatMap { case ->
    case.fields.map { Edited("$name-${case.name}-${it.name}", case.name, it) }
}

/** The control of each parameter of [story], as Storybook takes them. */
internal fun controls(
    story: StorybookStory,
    stories: List<StorybookStory>,
    assets: List<StorybookAsset>,
): Map<String, Any> = buildMap {
    for (parameter in story.parameters) {
        val used: Map<String, Int> = story.used(parameter, assets)
        val control: Map<String, Any> = control(parameter, stories, assets, used)
        val description: String? = story.kdoc.parameters[parameter.name]
        put(
            parameter.name,
            if (description == null) control else control + ("description" to description),
        )
        // Right under it, and only while its case is chosen
        for (edited in parameter.edited()) {
            val shown: Map<String, Any> =
                mapOf(
                    "name" to "↳ ${edited.field.name}",
                    "if" to mapOf("arg" to parameter.name, "eq" to edited.case),
                )
            put(edited.key, control(edited.field, stories, assets) + shown)
        }
    }
}

private fun control(
    parameter: StorybookParameter,
    stories: List<StorybookStory>,
    assets: List<StorybookAsset>,
    used: Map<String, Int> = emptyMap(),
): Map<String, Any> =
    when (parameter.type) {
        "string",
        "string?" -> mapOf("control" to "text")
        "boolean" -> mapOf("control" to "boolean")
        "enum",
        "sealed" -> mapOf("control" to "select", "options" to parameter.options)
        "action" -> mapOf("control" to false)
        "icon",
        "image" -> assetList(parameter, assets.filter { it.type == parameter.type }, used)
        "sample" -> chosen(parameter, stories)
        else -> mapOf("control" to "number")
    }

/**
 * The icons or images by name, first the ones in use, with how many times; the panel `Slots` shows
 * them drawn.
 */
private fun assetList(
    parameter: StorybookParameter,
    assets: List<StorybookAsset>,
    used: Map<String, Int>,
): Map<String, Any> {
    // The sort is stable: the ones without uses keep the order of their names
    val ordered: List<StorybookAsset> = assets.sortedByDescending { used[it.key] ?: 0 }
    val nothing: List<String> = if (parameter.nullable) listOf("-") else emptyList()
    val labels: Map<String, String> =
        mapOf("" to "(sample)", "-" to "(none)") +
            ordered.associate { asset ->
                val times: Int? = used[asset.key]
                asset.key to if (times == null) asset.name else "${asset.name} · $times in use"
            }
    return mapOf(
        "control" to mapOf("type" to "select", "labels" to labels),
        "options" to listOf("") + nothing + ordered.map { it.key },
    )
}

/** The list of what can stand for [parameter]: its sample, nothing, or any component. */
private fun chosen(parameter: StorybookParameter, stories: List<StorybookStory>): Map<String, Any> {
    if (!parameter.isChosen) return mapOf("control" to false)
    val components: List<StorybookStory> =
        if (parameter.isSlot) stories.filterNot { it.isScreen }.sortedBy { it.function }
        else emptyList()
    val nothing: List<String> = if (parameter.nullable) listOf("-") else emptyList()
    val labels: Map<String, String> =
        mapOf("" to if (parameter.isSlot) "(placeholder)" else "(sample)", "-" to "(none)") +
            components.associate { it.urlKey to it.function }
    return mapOf(
        "control" to mapOf("type" to "select", "labels" to labels),
        "options" to listOf("") + nothing + components.map { it.urlKey },
    )
}
