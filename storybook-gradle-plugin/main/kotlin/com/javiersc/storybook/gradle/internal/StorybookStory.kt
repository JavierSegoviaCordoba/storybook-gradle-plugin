package com.javiersc.storybook.gradle.internal

internal data class StorybookStory(
    val packageName: String,
    val function: String,
    val group: String,
    val name: String,
    val parameters: List<StorybookParameter>,
    /** The whole function, as written. */
    val code: String,
    val kdoc: Kdoc = Kdoc(),
    val isScreen: Boolean = false,
    /** How many times the code calls it. */
    val uses: Int = 0,
    /** By parameter, the icons or images that the code passes to it, and how many times. */
    val assetUses: Map<String, Map<String, Int>> = emptyMap(),
    /** Its id in the address of Storybook, empty when Storybook makes it of its place. */
    val address: String = "",
    /** How Kotlin calls it. */
    val kotlin: String = "$packageName.$function",
) {
    val id: String = "$packageName.$function"

    /** How the code that imports it calls it. */
    val call: String = kotlin.substringAfterLast('.')

    /** Its id as Storybook accepts it in a URL: without dots. */
    val urlKey: String = id.replace('.', '-')

    /**
     * The icons or images of [assets] that the code passes to [parameter], and how many times.
     * Nothing else can be chosen for it, whatever was counted.
     */
    fun used(parameter: StorybookParameter, assets: List<StorybookAsset>): Map<String, Int> {
        if (!parameter.isAsset) return emptyMap()
        val known: Set<String> =
            assets.filter { it.type == parameter.type }.mapTo(mutableSetOf()) { it.key }
        return assetUses[parameter.name].orEmpty().filterKeys { it in known }
    }
}

/** What the KDoc of a component says: about itself, and about each of its `@param`. */
internal data class Kdoc(
    val description: String = "",
    val parameters: Map<String, String> = emptyMap(),
)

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
    val enumClass: String = "",
    val options: List<String> = emptyList(),
    /** How many values a callback receives. */
    val arguments: Int = 0,
    /** The Kotlin of what has no control. */
    val sample: String = "",
    /** The parameter whose new value a callback gives, if there is one. */
    val changes: String = "",
    val nullable: Boolean = false,
    /** Whether it receives content, so any component can be chosen for it. */
    val isSlot: Boolean = false,
    val cases: List<StorybookCase> = emptyList(),
    /** The [options] of an enum as the code that imports it reads. */
    val written: List<String> = emptyList(),
    /** How Kotlin names it. */
    val kotlin: String = name,
) {
    /** Whether it has a list to choose what stands for it, or nothing. */
    val isChosen: Boolean = isSlot || (type == "sample" && nullable)

    /** Whether it is chosen among the icons or images of the project. */
    val isAsset: Boolean = type == "icon" || type == "image"
}

/** A case of a sealed type, and the arguments of its constructor that are edited. */
internal data class StorybookCase(
    val name: String,
    val kotlin: String,
    /** As the code that imports it reads. */
    val written: String,
    /** The Kotlin of the case with nothing chosen. */
    val sample: String,
    val isPublic: Boolean,
    val fixed: List<String>,
    val fields: List<StorybookParameter>,
)

/** An icon or an image of the project, that can be chosen for a parameter. */
internal data class StorybookAsset(
    val name: String,
    val call: String,
    val type: String = "icon",
    /** How Kotlin reads it. */
    val kotlin: String = call,
    /** As the code that imports it reads. */
    val written: String = name,
) {
    /** Its value in Storybook, whose URL takes no dots. */
    val key: String = keyOf(call)

    companion object {
        fun keyOf(call: String): String = call.replace('.', '-')
    }
}
