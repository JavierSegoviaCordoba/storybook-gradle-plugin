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
    /** How many times the code calls it. */
    val uses: Int = 0,
    /** By parameter, the icons or images that the code passes to it, and how many times. */
    val assetUses: Map<String, Map<String, Int>> = emptyMap(),
    /** Its id in the address of Storybook, empty when Storybook makes it of its place. */
    val address: String = "",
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
    val cases: List<StorybookCase> = emptyList(),
) {
    /** Whether it has a list to choose what stands for it, or nothing. */
    val isChosen: Boolean = isSlot || (type == "sample" && nullable)
}

/** A case of a sealed type, and the arguments of its constructor that are edited. */
internal data class StorybookCase(
    val name: String,
    val call: String,
    val fixed: List<String>,
    val fields: List<StorybookParameter>,
)

/** An icon or an image of the project, that can be chosen for a parameter. */
internal data class StorybookAsset(val name: String, val call: String, val type: String = "icon") {
    /** Its value in Storybook, whose URL takes no dots. */
    val key: String = keyOf(call)

    companion object {
        fun keyOf(call: String): String = call.replace('.', '-')
    }
}
