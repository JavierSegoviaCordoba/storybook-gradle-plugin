package com.javiersc.storybook.gradle.internal

import org.gradle.api.IsolatedAction
import org.gradle.api.Project

/**
 * Runs in each project on its own, as project isolation asks: it only knows the [paths] of the
 * others, and takes what they offer through dependencies.
 */
internal class AggregateStorybook(
    private val aggregator: String,
    private val paths: ArrayList<String>,
) : IsolatedAction<Project> {

    override fun execute(target: Project) {
        // Every project is asked for its uses, so every one answers, if only with nothing
        configureStorybookUsage(target)
        if (target.path == aggregator) {
            // It applies `com.javiersc.storybook` itself, next to its Kotlin, which it needs
            for (path in paths - target.path) {
                val project = target.dependencies.project(mapOf("path" to path))
                target.dependencies.add("storybookUsage", project)
            }
        } else {
            target.pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
                target.pluginManager.apply(StorybookModulePlugin::class.java)
            }
        }
    }
}
