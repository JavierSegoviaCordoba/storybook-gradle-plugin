package com.javiersc.storybook.gradle.internal

import groovy.json.JsonOutput

internal fun List<StorybookStory>.commonPackagePrefix(): String {
    val packages: List<List<String>> = map { it.packageName.split(".") }
    // The last part is kept, so a single package still has its folder
    var length = 0
    while (
        packages.all { it.size > length + 1 } && packages.map { it[length] }.distinct().size == 1
    ) {
        length++
    }
    return packages.first().take(length).joinToString(".")
}

internal fun storyJs(
    story: StorybookStory,
    prefix: String,
    stories: List<StorybookStory>,
    assets: List<StorybookAsset> = emptyList(),
    counted: Boolean = false,
): String {
    val name: String = story.shownName
    val title: String = story.title(prefix)
    val id: String = if (story.address.isEmpty()) "" else "\n  id: '${story.address}',"
    val kdoc: Kdoc = kdocOf(story.code)
    val controls: Map<String, Any> = controls(story, kdoc, stories, assets)
    // Storybook orders the rows as the values: what is in a case goes right after its parameter
    val args: Map<String, Any> = buildMap {
        for (parameter in story.parameters) {
            val type: String = parameter.type
            if (type != "action" && (type != "sample" || parameter.isChosen)) {
                // It starts with the icon or image that the code passes to it the most
                val used: String? = story.assetUses[parameter.name]?.maxByOrNull { it.value }?.key
                put(parameter.name, used ?: parameter.typedValue())
            }
            for (edited in parameter.edited()) put(edited.key, edited.field.typedValue())
        }
    }
    val parameters: List<Map<String, Any>> =
        story.parameters.map { parameter ->
            parameter.written() +
                ("cases" to
                    parameter.cases.associate { case ->
                        case.name to case.fields.map { it.written() }
                    })
        }
    fun json(value: Any): String = JsonOutput.toJson(value)
    val source: String =
        "source: { language: 'kotlin', transform: " +
            "code(${json(story.function)}, ${json(parameters)}) }"
    val description: String =
        if (kdoc.description.isEmpty()) ""
        else "description: { component: ${json(kdoc.description)} }, "
    val slots: List<Map<String, Any>> =
        story.parameters
            .filter { it.isSlot || it.type == "icon" || it.type == "image" }
            .map {
                val asset: String = if (it.isSlot) "" else it.type
                val slot: Map<String, Any> =
                    mapOf("name" to it.name, "nullable" to it.nullable, "asset" to asset)
                val used: Map<String, Int>? = story.assetUses[it.name]
                if (used == null) slot else slot + ("used" to used)
            }
    return """
        |import { code, paint } from '../story.js';
        |
        |export default {
        |  title: ${json(title)},$id
        |  tags: ${json(story.tags(counted))},
        |  argTypes: ${json(controls)},
        |  args: ${json(args)},
        |  parameters: {
        |    generated: ${json(story.code)},
        |    slots: ${json(slots)},
        |    docs: { $description$source },
        |  },
        |};
        |
        |export const Story = { name: ${json(name)}, render: paint(${json(story.id)}) };
        |"""
        .trimMargin()
}

/** Its place in the sidebar. */
internal fun StorybookStory.title(prefix: String): String {
    val root: String = if (isScreen) "Screens" else "Components"
    return listOf(root, folder(prefix), shownName).filter { it.isNotEmpty() }.joinToString("/")
}

/** Its folder in the sidebar: its group, or else its package. */
internal fun StorybookStory.folder(prefix: String): String = group.ifEmpty {
    packageName.removePrefix(prefix).trim('.').replace('.', '/')
}

internal val StorybookStory.shownName: String
    get() = name.ifEmpty { function }

/** What Storybook writes in the code of a parameter. */
private fun StorybookParameter.written(): Map<String, String> =
    mapOf("name" to name, "type" to type, "enum" to enumClass.substringAfterLast('.'))

private fun StorybookParameter.typedValue(): Any =
    when (type) {
        "boolean" -> value.toBoolean()
        "int" -> value.toInt()
        "float",
        "double" -> value.toDouble()
        else -> value
    }

/** A field of a case of a sealed type, under the key of its control. */
private class Edited(val key: String, val case: String, val field: StorybookParameter)

private fun StorybookParameter.edited(): List<Edited> = cases.flatMap { case ->
    case.fields.map { Edited("$name-${case.name}-${it.name}", case.name, it) }
}

private fun controls(
    story: StorybookStory,
    kdoc: Kdoc,
    stories: List<StorybookStory>,
    assets: List<StorybookAsset>,
): Map<String, Any> = buildMap {
    for (parameter in story.parameters) {
        val used: Map<String, Int> = story.assetUses[parameter.name].orEmpty()
        val control: Map<String, Any> = control(parameter, stories, assets, used)
        val description: String? = kdoc.parameters[parameter.name]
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
