package com.javiersc.storybook.gradle.internal

import org.gradle.api.Project
import org.gradle.api.artifacts.Configuration
import org.gradle.api.attributes.Usage

private const val USAGE = "storybook-usage"

/**
 * Every module with the plugin offers what its code uses; `storybookUsage(project(":app"))` adds
 * what another one uses to the count of this one.
 *
 * @return what the chosen modules offer.
 */
internal fun configureStorybookUsage(project: Project): Configuration {
    val usage: Usage = project.objects.named(Usage::class.java, USAGE)
    val chosen = project.configurations.dependencyScope("storybookUsage")
    project.configurations.consumable("storybookUsageElements") { elements ->
        elements.attributes.attribute(Usage.USAGE_ATTRIBUTE, usage)
        elements.outgoing.artifact(project.layout.buildDirectory.dir("storybook/catalog")) {
            it.builtBy(project.tasks.matching { task -> task.name == "compileKotlinWasmJs" })
        }
    }
    return project.configurations
        .resolvable("storybookUsageClasspath") { classpath ->
            classpath.extendsFrom(chosen.get())
            classpath.attributes.attribute(Usage.USAGE_ATTRIBUTE, usage)
        }
        .get()
}
