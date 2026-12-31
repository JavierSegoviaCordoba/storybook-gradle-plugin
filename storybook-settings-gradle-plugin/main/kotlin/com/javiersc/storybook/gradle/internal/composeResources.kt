package com.javiersc.storybook.gradle.internal

import org.gradle.api.Project
import org.gradle.api.artifacts.Configuration
import org.gradle.api.attributes.Usage
import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.TaskCollection

private const val RESOURCES = "storybook-resources"

/** The images and fonts that the module and its libraries have for the web. */
public fun composeResources(project: Project): Provider<Directory> =
    project.layout.buildDirectory.dir(
        "kotlin-multiplatform-resources/aggregated-resources/wasmJs/composeResources"
    )

/**
 * What writes [composeResources], or nothing when the module doesn't use the ones of Compose.
 * Kotlin keeps the type of the task and its folder for itself, so its name is all that there is to
 * find it.
 */
public fun composeResourcesTask(project: Project): TaskCollection<*> =
    project.tasks.matching { it.name == "wasmJsAggregateResources" }

/** Offers [composeResources] to the aggregator, that serves them. */
internal fun offerComposeResources(project: Project) {
    val usage: Usage = project.objects.named(Usage::class.java, RESOURCES)
    project.configurations.consumable("storybookResourcesElements") { elements ->
        elements.attributes.attribute(Usage.USAGE_ATTRIBUTE, usage)
        elements.outgoing.artifact(composeResources(project)) {
            it.builtBy(composeResourcesTask(project))
        }
    }
}

/** The resources that the modules in `storybookUsage` offer. */
public fun storybookModuleResources(project: Project): Configuration {
    val usage: Usage = project.objects.named(Usage::class.java, RESOURCES)
    return project.configurations
        .resolvable("storybookResourcesClasspath") { classpath ->
            classpath.extendsFrom(project.configurations.getByName("storybookUsage"))
            classpath.isTransitive = false
            classpath.attributes.attribute(Usage.USAGE_ATTRIBUTE, usage)
        }
        .get()
}
