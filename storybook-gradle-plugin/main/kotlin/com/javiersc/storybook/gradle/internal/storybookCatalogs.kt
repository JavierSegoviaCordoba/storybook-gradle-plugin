package com.javiersc.storybook.gradle.internal

import groovy.json.JsonSlurper
import java.io.File

/** What the compiler wrote in [folders], of the source files that are still there. */
internal fun catalogs(folders: Iterable<File>): List<Map<*, *>> =
    jsonFiles(folders)
        .map { JsonSlurper().parse(it, "UTF-8") as Map<*, *> }
        .filter { File(it["source"] as String).exists() }

internal fun jsonFiles(folders: Iterable<File>): List<File> = folders.flatMap {
    it.listFiles().orEmpty().asList()
}
