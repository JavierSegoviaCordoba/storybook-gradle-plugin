package com.javiersc.storybook.gradle.internal

internal data class StorybookStory(
    val packageName: String,
    val function: String,
    val group: String,
    val name: String,
    val parameters: List<StorybookParameter>,
    /** The whole function, as written. */
    val code: String,
    val isScreen: Boolean = false,
) {
    val id: String = "$packageName.$function"

    /** Its id as Storybook accepts it in a URL: without dots. A package has no `-`. */
    val urlKey: String = id.replace('.', '-')
}

/** The composable around every story, with the parameter that receives it. */
internal data class StorybookTheme(
    val function: String,
    val content: String,
    val parameters: List<StorybookParameter>,
)

internal data class StorybookParameter(
    val name: String,
    val type: String,
    val value: String,
    val enumClass: String,
    val options: List<String>,
    val arguments: Int,
    val samples: List<String>,
    val nullable: Boolean = false,
    /** Whether it receives content, so any component can be chosen for it. */
    val isSlot: Boolean = false,
) {
    /** Whether it has a list to choose what stands for it, or nothing. */
    val isChosen: Boolean = isSlot || (type == "sample" && nullable)
}
