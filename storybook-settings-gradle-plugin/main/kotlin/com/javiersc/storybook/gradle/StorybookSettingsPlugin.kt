package com.javiersc.storybook.gradle

import com.javiersc.storybook.gradle.internal.AggregateStorybook
import org.gradle.api.Plugin
import org.gradle.api.initialization.ProjectDescriptor
import org.gradle.api.initialization.Settings

/**
 * `id("com.javiersc.storybook.settings")` in `settings.gradle.kts`: Storybook reaches every module
 * with Compose, and its uses are counted in the aggregator, without touching any module.
 */
public class StorybookSettingsPlugin : Plugin<Settings> {

    override fun apply(target: Settings) {
        val extension =
            target.extensions.create("storybook", StorybookSettingsExtension::class.java)
        extension.aggregator.convention(":")
        target.gradle.settingsEvaluated { settings ->
            val paths: ArrayList<String> = ArrayList(paths(settings.rootProject))
            val aggregator: String = extension.aggregator.get()
            require(aggregator in paths) {
                "storybook: there is no project `$aggregator` to be the aggregator"
            }
            settings.gradle.lifecycle.beforeProject(AggregateStorybook(aggregator, paths))
        }
    }

    private fun paths(project: ProjectDescriptor): List<String> =
        listOf(project.path) + project.children.flatMap(::paths)
}
