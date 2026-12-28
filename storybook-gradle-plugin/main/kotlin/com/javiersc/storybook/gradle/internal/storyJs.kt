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

internal fun storyJs(story: StorybookStory, prefix: String): String {
    val folder: String =
        story.group.ifEmpty {
            story.packageName.removePrefix(prefix).trim('.').replace('.', '/')
        }
    val name: String = story.name.ifEmpty { story.function }
    val title: String = listOf(folder, name).filter { it.isNotEmpty() }.joinToString("/")
    val kdoc: Kdoc = kdocOf(story.code)
    val controls: Map<String, Any> = controls(story, kdoc)
    val args: Map<String, Any> =
        story.parameters
            .filter { it.type !in listOf("action", "sample") }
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
    return """
        |import { code, paint } from '../story.js';
        |
        |export default {
        |  title: ${json(title)},
        |  argTypes: ${json(controls)},
        |  args: ${json(args)},
        |  parameters: {
        |    generated: ${json(story.code)},
        |    docs: { $description$source },
        |  },
        |};
        |
        |export const Story = { name: ${json(name)}, render: paint(${json(story.id)}) };
        |"""
        .trimMargin()
}

private fun controls(story: StorybookStory, kdoc: Kdoc): Map<String, Any> {
    return story.parameters.associate { parameter ->
        val control: Map<String, Any> =
            when (parameter.type) {
                "string",
                "string?" -> mapOf("control" to "text")
                "boolean" -> mapOf("control" to "boolean")
                "enum",
                "sealed" -> mapOf("control" to "select", "options" to parameter.options)
                "action",
                "sample" -> mapOf("control" to false)
                else -> mapOf("control" to "number")
            }
        val description: String? = kdoc.parameters[parameter.name]
        parameter.name to
            if (description == null) control else control + ("description" to description)
    }
}
