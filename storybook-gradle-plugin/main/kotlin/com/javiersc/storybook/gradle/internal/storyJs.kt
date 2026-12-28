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
): String {
    val folder: String = story.folder(prefix)
    val name: String = story.shownName
    val title: String = listOf(folder, name).filter { it.isNotEmpty() }.joinToString("/")
    val kdoc: Kdoc = kdocOf(story.code)
    val controls: Map<String, Any> = controls(story, kdoc, stories)
    val args: Map<String, Any> =
        story.parameters
            .filter { it.type != "action" && (it.type != "sample" || it.isChosen) }
            .associate { parameter ->
                parameter.name to
                    when (parameter.type) {
                        "boolean" -> parameter.value.toBoolean()
                        "int" -> parameter.value.toInt()
                        "float",
                        "double" -> parameter.value.toDouble()
                        else -> parameter.value
                    }
            }
    val parameters: List<Map<String, String>> =
        story.parameters.map {
            mapOf(
                "name" to it.name,
                "type" to it.type,
                "enum" to it.enumClass.substringAfterLast('.'),
            )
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
            .filter { it.isSlot }
            .map { mapOf("name" to it.name, "nullable" to it.nullable) }
    return """
        |import { code, paint } from '../story.js';
        |
        |export default {
        |  title: ${json(title)},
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

/** Its folder in the sidebar: its group, or else its package. */
internal fun StorybookStory.folder(prefix: String): String = group.ifEmpty {
    packageName.removePrefix(prefix).trim('.').replace('.', '/')
}

internal val StorybookStory.shownName: String
    get() = name.ifEmpty { function }

private fun controls(
    story: StorybookStory,
    kdoc: Kdoc,
    stories: List<StorybookStory>,
): Map<String, Any> {
    return story.parameters.associate { parameter ->
        val control: Map<String, Any> =
            when (parameter.type) {
                "string",
                "string?" -> mapOf("control" to "text")
                "boolean" -> mapOf("control" to "boolean")
                "enum",
                "sealed" -> mapOf("control" to "select", "options" to parameter.options)
                "action" -> mapOf("control" to false)
                "sample" -> chosen(parameter, stories)
                else -> mapOf("control" to "number")
            }
        val description: String? = kdoc.parameters[parameter.name]
        parameter.name to
            if (description == null) control else control + ("description" to description)
    }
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
