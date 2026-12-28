package com.javiersc.storybook.gradle.internal

import groovy.json.JsonOutput

/** A group of tokens of the theme, as its colors, which has a page. */
internal data class StorybookTokens(val name: String, val tokens: List<StorybookToken>) {
    val id: String = "tokens:$name"
}

/** A token, and the Kotlin that reads it inside the theme. */
internal data class StorybookToken(val name: String, val read: String)

/** Its page, which only shows: there is nothing to choose in it. */
internal fun tokensJs(group: StorybookTokens): String {
    val title: String = "Tokens/" + group.name.replaceFirstChar { it.uppercase() }
    fun json(value: Any): String = JsonOutput.toJson(value)
    return """
        |import { paint } from '../story.js';
        |
        |export default {
        |  title: ${json(title)},
        |  tags: ['!autodocs'],
        |  parameters: { controls: { disable: true } },
        |};
        |
        |export const Story = { name: ${json(group.name)}, render: paint(${json(group.id)}) };
        |"""
        .trimMargin()
}
