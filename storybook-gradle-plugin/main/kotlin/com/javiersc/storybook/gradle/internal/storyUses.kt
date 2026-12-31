package com.javiersc.storybook.gradle.internal

import groovy.json.JsonOutput

/** The calls of each function in all the [files]. */
internal fun storyUses(files: List<CatalogFile>): Map<String, Int> {
    val uses: MutableMap<String, Int> = mutableMapOf()
    for (counted in files.map { it.content.entry("uses") }) {
        for (function in counted.keys) uses.merge(function, counted.number(function), Int::plus)
    }
    return uses
}

/**
 * The icons and images that each parameter receives in all the [files], by
 * `package.function#parameter`, with the key of each one and how many times it is passed.
 */
internal fun storyAssetUses(files: List<CatalogFile>): Map<String, Map<String, Int>> {
    val uses: MutableMap<String, MutableMap<String, Int>> = mutableMapOf()
    for (counted in files.map { it.content.entry("assetUses") }) {
        for (parameter in counted.keys) {
            val total: MutableMap<String, Int> = uses.getOrPut(parameter) { sortedMapOf() }
            val assets: CatalogEntry = counted.entry(parameter)
            for (call in assets.keys) {
                total.merge(StorybookAsset.keyOf(call), assets.number(call), Int::plus)
            }
        }
    }
    return uses
}

/** The boxes of the filter of Storybook, when something has been [counted]. */
internal fun StorybookStory.tags(counted: Boolean): List<String> =
    when {
        !counted -> emptyList()
        uses == 0 -> listOf("Unused")
        uses < MANY -> listOf("Used")
        else -> listOf("Used", "Used $MANY+ times")
    }

/** What the button `Order` lists. */
internal fun usesJs(stories: List<StorybookStory>, prefix: String): String {
    val listed: List<Map<String, Any>> =
        stories
            .filterNot { it.isScreen }
            .map {
                mapOf(
                    "title" to it.title(prefix),
                    "name" to it.shownName,
                    "group" to it.folder(prefix),
                    "uses" to it.uses,
                )
            }
    return "export const USES = ${JsonOutput.toJson(listed)};\n"
}

private const val MANY = 10
