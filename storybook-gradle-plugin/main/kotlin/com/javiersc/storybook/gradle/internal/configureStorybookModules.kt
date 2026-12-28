package com.javiersc.storybook.gradle.internal

import org.gradle.api.Project
import org.gradle.api.artifacts.Configuration
import org.gradle.api.artifacts.Dependency
import org.gradle.api.artifacts.component.ProjectComponentIdentifier
import org.gradle.api.artifacts.result.ResolvedDependencyResult
import org.gradle.api.attributes.Usage
import org.gradle.api.file.FileCollection
import org.gradle.api.provider.Provider
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import org.jetbrains.kotlin.gradle.targets.js.KotlinWasmTargetAttribute

/**
 * The paths of the modules of `storybookUsage` that have a `wasmJs` target, so their components can
 * be painted. Gradle answers it: asking the projects would break project isolation.
 */
internal fun wasmModules(project: Project): Provider<List<String>> {
    val chosen = project.configurations.named("storybookUsage")
    val classpath: Configuration =
        project.configurations
            .resolvable("storybookModulesClasspath") { modules ->
                modules.extendsFrom(chosen.get())
                modules.isTransitive = false
                val usage = project.objects.named(Usage::class.java, "kotlin-api")
                modules.attributes.attribute(Usage.USAGE_ATTRIBUTE, usage)
                modules.attributes.attribute(KotlinPlatformType.attribute, KotlinPlatformType.wasm)
                modules.attributes.attribute(
                    KotlinWasmTargetAttribute.wasmTargetAttribute,
                    KotlinWasmTargetAttribute.js,
                )
            }
            .get()
    // A module without that target is just not resolved
    return classpath.incoming.resolutionResult.rootComponent.map { root ->
        root.dependencies
            .filterIsInstance<ResolvedDependencyResult>()
            .map { it.selected.id }
            .filterIsInstance<ProjectComponentIdentifier>()
            .map { it.projectPath }
    }
}

/** Lets what paints the components see the ones of [modules]. */
internal fun dependOnModules(
    project: Project,
    configuration: String,
    modules: Provider<List<String>>,
) {
    val dependencies = project.objects.listProperty(Dependency::class.java)
    dependencies.set(
        modules.map { paths ->
            paths.map { project.dependencies.project(mapOf("path" to it)) }
        }
    )
    project.configurations.named(configuration).configure {
        it.dependencies.addAllLater(dependencies)
    }
}

/** The catalogs of [modules], among the ones of [usages]. */
internal fun catalogsOf(usages: Configuration, modules: Provider<List<String>>): FileCollection =
    usages.incoming
        .artifactView { view ->
            view.componentFilter {
                it is ProjectComponentIdentifier && it.projectPath in modules.get()
            }
        }
        .files
