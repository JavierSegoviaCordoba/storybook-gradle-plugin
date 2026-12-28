package com.javiersc.storybook.gradle.internal

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import org.jetbrains.kotlin.gradle.plugin.KotlinTargetsContainer

/**
 * What a Kotlin Multiplatform module that is not the aggregator needs: its components declared and
 * its code read.
 */
internal class StorybookModulePlugin : Plugin<Project> {

    override fun apply(target: Project) {
        target.pluginManager.apply(StorybookCompilerPlugin::class.java)
        target.afterEvaluate { addAnnotations(it) }
    }

    /** `@StoryComponent` and the like, for the module to declare its components. */
    private fun addAnnotations(project: Project) {
        val kotlin = project.extensions.findByName("kotlin") as? KotlinTargetsContainer ?: return
        // The annotations have no Android variant yet
        if (kotlin.targets.any { it.platformType == KotlinPlatformType.androidJvm }) return
        project.dependencies.add(
            "commonMainImplementation",
            "com.javiersc.storybook:storybook-runtime:$storybookVersion",
        )
    }
}
