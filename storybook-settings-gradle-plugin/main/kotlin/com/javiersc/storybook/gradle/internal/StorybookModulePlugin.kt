package com.javiersc.storybook.gradle.internal

import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * What a Kotlin Multiplatform module that is not the aggregator needs: its components declared and
 * its code read.
 */
internal class StorybookModulePlugin : Plugin<Project> {

    override fun apply(target: Project) {
        target.pluginManager.apply(StorybookCompilerPlugin::class.java)
        // `@StoryComponent` and the like; Android takes the ones of the JVM
        target.dependencies.add(
            "commonMainImplementation",
            "com.javiersc.storybook:storybook-runtime:$storybookVersion",
        )
    }
}
