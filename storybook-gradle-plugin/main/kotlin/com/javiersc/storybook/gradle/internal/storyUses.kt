package com.javiersc.storybook.gradle.internal

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.io.File

/** The calls of each function, adding those of the catalogs of [others] to the [local] ones. */
internal fun storyUses(local: List<Map<*, *>>, others: List<File>): Map<String, Int> {
    val read: List<Map<*, *>> =
        others
            .map { JsonSlurper().parse(it, "UTF-8") as Map<*, *> }
            .filter { File(it["source"] as String).exists() }
    val uses: MutableMap<String, Int> = mutableMapOf()
    for (entry in local + read) {
        for ((function, times) in entry["uses"] as? Map<*, *> ?: continue) {
            uses.merge(function as String, (times as Number).toInt(), Int::plus)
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
