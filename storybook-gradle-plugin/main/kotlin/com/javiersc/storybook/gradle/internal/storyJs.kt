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
    val controls: Map<String, Any> =
        story.parameters.associate { parameter ->
            parameter.name to
                when (parameter.type) {
                    "string",
                    "string?" -> mapOf("control" to "text")
                    "boolean" -> mapOf("control" to "boolean")
                    "enum" -> mapOf("control" to "select", "options" to parameter.options)
                    "action",
                    "slot",
                    "icon" -> mapOf("control" to false)
                    else -> mapOf("control" to "number")
                }
        }
    val args: Map<String, Any> =
        story.parameters
            .filter { it.type !in listOf("action", "slot", "icon") }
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
    return """
        |import { code, paint } from '../story.js';
        |
        |export default {
        |  title: ${json(title)},
        |  argTypes: ${json(controls)},
        |  args: ${json(args)},
        |  parameters: {
        |    generated: ${json(story.code)},
        |    docs: { source: { language: 'kotlin', transform: code(${json(story.function)}, ${json(parameters)}) } },
        |  },
        |};
        |
        |export const Story = { name: ${json(name)}, render: paint(${json(story.id)}) };
        |"""
        .trimMargin()
}
