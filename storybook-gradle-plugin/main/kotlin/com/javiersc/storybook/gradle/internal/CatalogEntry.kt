package com.javiersc.storybook.gradle.internal

import groovy.json.JsonSlurper
import java.io.File

/** An object of the JSON that the compiler writes, [name] being what the errors call it. */
internal class CatalogEntry(private val values: Map<*, *>, private val name: String) {

    fun text(key: String): String = values[key] as? String ?: wrong(key)

    fun number(key: String): Int = (values[key] as? Number ?: wrong(key)).toInt()

    fun flag(key: String): Boolean = values[key] as? Boolean ?: wrong(key)

    fun entry(key: String): CatalogEntry = entryOf(key, values[key])

    fun texts(key: String): List<String> = list(key).map { it as? String ?: wrong(key) }

    fun entries(key: String): List<CatalogEntry> = list(key).map { entryOf(key, it) }

    /** The names of what it has. */
    val keys: List<String>
        get() = values.keys.map { "$it" }

    private fun list(key: String): List<*> = values[key] as? List<*> ?: wrong(key)

    private fun entryOf(key: String, value: Any?): CatalogEntry =
        CatalogEntry(value as? Map<*, *> ?: wrong(key), name)

    private fun wrong(key: String): Nothing =
        error("`$key` is not as expected in $name: compile again with `--rerun-tasks`.")
}

/** What the compiler wrote of a file, whose [source] it was. */
internal class CatalogFile(val source: File, val content: CatalogEntry)

/** What the compiler wrote in [folders], a JSON for each file of the code that has something. */
internal fun catalogFiles(folders: Iterable<File>): List<CatalogFile> =
    folders
        .flatMap { it.listFiles().orEmpty().asList() }
        .map { file ->
            val content = CatalogEntry(JsonSlurper().parse(file, "UTF-8") as Map<*, *>, file.path)
            // The path is from the catalog
            CatalogFile(file.resolveSibling(content.text("source")).normalize(), content)
        }
