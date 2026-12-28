package com.javiersc.storybook.gradle.internal

import java.util.concurrent.Callable
import org.gradle.api.Project
import org.gradle.api.artifacts.Configuration
import org.gradle.api.attributes.Usage

private const val USAGE = "storybook-usage"
private const val RESOURCES = "storybook-resources"
private const val CLASSPATH = "storybookUsageClasspath"

/**
 * Every module offers what its code uses; the module of the Storybook takes what the ones in
 * `storybookUsage` offer. It uses nothing of Kotlin, so it fits any module, and it can be called
 * twice.
 *
 * @return what the chosen modules offer.
 */
public fun configureStorybookUsage(project: Project): Configuration {
    project.configurations.findByName(CLASSPATH)?.let {
        return it
    }
    val usage: Usage = project.objects.named(Usage::class.java, USAGE)
    val chosen = project.configurations.dependencyScope("storybookUsage")
    project.configurations.consumable("storybookUsageElements") { elements ->
        elements.attributes.attribute(Usage.USAGE_ATTRIBUTE, usage)
        elements.outgoing.artifact(project.layout.buildDirectory.dir("storybook/catalog")) {
            it.builtBy(Callable { compileTasks(project) })
        }
    }
    offerResources(project)
    return project.configurations
        .resolvable(CLASSPATH) { classpath ->
            classpath.extendsFrom(chosen.get())
            classpath.attributes.attribute(Usage.USAGE_ATTRIBUTE, usage)
        }
        .get()
}

/** The images and fonts of the module, for the aggregator to serve them. */
private fun offerResources(project: Project) {
    val usage: Usage = project.objects.named(Usage::class.java, RESOURCES)
    project.configurations.consumable("storybookResourcesElements") { elements ->
        elements.attributes.attribute(Usage.USAGE_ATTRIBUTE, usage)
        elements.outgoing.artifact(
            project.layout.buildDirectory.dir(
                "kotlin-multiplatform-resources/aggregated-resources/wasmJs/composeResources"
            )
        ) {
            it.builtBy(project.tasks.matching { task -> task.name == "wasmJsAggregateResources" })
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

/** What writes the catalog; asked late, when the module has declared its targets. */
private fun compileTasks(project: Project): List<Any> =
    // Whatever applied Kotlin, and only then, as without it its classes may not be there
    if (project.extensions.findByName("kotlin") != null) {
        listOfNotNull(read(project)?.compileTaskProvider)
    } else {
        emptyList()
    }
