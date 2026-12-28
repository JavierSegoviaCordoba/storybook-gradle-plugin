package com.javiersc.storybook.gradle.internal

internal data class StorybookStory(
    val packageName: String,
    val function: String,
    val group: String,
    val name: String,
    val parameters: List<StorybookParameter>,
) {
    val id: String = "$packageName.$function"
}

internal data class StorybookParameter(
    val name: String,
    val type: String,
    val value: String,
    val enumClass: String,
    val options: List<String>,
)
