package com.javiersc.storybook.gradle.internal

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.io.File

/** The calls of each function, adding those of the catalogs of [others] to the [local] ones. */
internal fun storyUses(local: List<Map<*, *>>, others: List<File>): Map<String, Int> {
    val uses: MutableMap<String, Int> = mutableMapOf()
    for (entry in local + existing(others)) {
        for ((function, times) in entry["uses"] as? Map<*, *> ?: continue) {
            uses.merge(function as String, (times as Number).toInt(), Int::plus)
        }
    }
    return uses
}

/**
 * The icons and images that each parameter receives, by `package.function#parameter`, with the key
 * of each one and how many times it is passed.
 */
internal fun storyAssetUses(
    local: List<Map<*, *>>,
    others: List<File>,
): Map<String, Map<String, Int>> {
    val uses: MutableMap<String, MutableMap<String, Int>> = mutableMapOf()
    for (entry in local + existing(others)) {
        for ((parameter, assets) in entry["assetUses"] as? Map<*, *> ?: continue) {
            val counted: MutableMap<String, Int> =
                uses.getOrPut(parameter as String) { sortedMapOf() }
            for ((call, times) in assets as Map<*, *>) {
                val key: String = StorybookAsset.keyOf(call as String)
                counted.merge(key, (times as Number).toInt(), Int::plus)
            }
        }
    }
    return uses
}

/** The catalogs whose source file is still there. */
private fun existing(catalogs: List<File>): List<Map<*, *>> =
    catalogs
        .map { JsonSlurper().parse(it, "UTF-8") as Map<*, *> }
        .filter { File(it["source"] as String).exists() }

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
