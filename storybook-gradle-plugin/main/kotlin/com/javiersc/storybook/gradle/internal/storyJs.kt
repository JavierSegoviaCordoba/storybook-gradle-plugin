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
    val kdoc: Kdoc = story.kdoc
    val controls: Map<String, Any> = controls(story, stories, assets)
    // Storybook orders the rows as the values: what is in a case goes right after its parameter
    val args: Map<String, Any> = buildMap {
        for (parameter in story.parameters) {
            val type: String = parameter.type
            if (type != "action" && (type != "sample" || parameter.isChosen)) {
                // It starts with the icon or image that the code passes to it the most
                val used: String? = story.used(parameter, assets).maxByOrNull { it.value }?.key
                put(parameter.name, used ?: parameter.typedValue())
            }
            for (edited in parameter.edited()) put(edited.key, edited.field.typedValue())
        }
    }
    val parameters: List<Map<String, Any>> =
        story.parameters.map { parameter ->
            parameter.written() + ("cases" to parameter.cases.associate { it.name to it.written() })
        }
    val changes: Map<String, String> = story.changes()
    fun json(value: Any): String = JsonOutput.toJson(value)
    val source: String =
        "source: { language: 'kotlin', transform: " +
            "code(${json(story.call)}, ${json(parameters)}) }"
    val description: String =
        if (kdoc.description.isEmpty()) ""
        else "description: { component: ${json(kdoc.description)} }, "
    val slots: List<Map<String, Any>> =
        story.parameters
            .filter { it.isSlot || it.isAsset }
            .map {
                val asset: String = if (it.isSlot) "" else it.type
                val slot: Map<String, Any> =
                    mapOf("name" to it.name, "nullable" to it.nullable, "asset" to asset)
                val used: Map<String, Int> = story.used(it, assets)
                if (used.isEmpty()) slot else slot + ("used" to used)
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
        |export const Story = { name: ${json(name)}, render: paint(${json(story.urlKey)}, ${json(changes)}) };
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

/** The parameter that each callback changes. */
internal fun StorybookStory.changes(): Map<String, String> =
    parameters.filter { it.changes.isNotEmpty() }.associate { it.name to it.changes }

private fun StorybookCase.written(): Map<String, Any> =
    mapOf("written" to written, "fields" to fields.map { it.written() })

/** What Storybook writes in the code of a parameter. */
private fun StorybookParameter.written(): Map<String, Any> =
    mapOf(
        "name" to name,
        "kotlin" to kotlin,
        "type" to type,
        "entries" to options.zip(written).toMap(),
    )
