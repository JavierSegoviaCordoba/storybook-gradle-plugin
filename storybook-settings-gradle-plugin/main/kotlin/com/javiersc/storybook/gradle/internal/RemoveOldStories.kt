package com.javiersc.storybook.gradle.internal

import groovy.json.JsonSlurper
import java.io.File
import org.gradle.api.Action
import org.gradle.api.Task

/**
 * Removes from [catalog] what was read of the files that are not there any more: compiling only
 * what changed says nothing of them.
 */
internal class RemoveOldStories(private val catalog: File) : Action<Task> {

    override fun execute(task: Task) {
        catalog.listFiles().orEmpty().filterNot(::hasSource).forEach(File::delete)
    }

    /** The path of the source is from the catalog. */
    private fun hasSource(entry: File): Boolean {
        val content = JsonSlurper().parse(entry, "UTF-8") as? Map<*, *>
        val source: String? = content?.get("source") as? String
        return source != null && entry.resolveSibling(source).exists()
    }
}
