package com.javiersc.storybook.gradle.internal

import com.github.gradle.node.npm.task.NpmTask
import com.javiersc.storybook.gradle.StorybookExtension
import org.gradle.api.Project
import org.gradle.api.artifacts.Configuration
import org.gradle.api.attributes.Usage
import org.gradle.api.file.ArchiveOperations
import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.TaskProvider
import org.gradle.kotlin.dsl.support.serviceOf
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import org.jetbrains.kotlin.gradle.tasks.Kotlin2JsCompile

private const val LINK = "compileStorybookDevelopmentExecutableKotlinWasmJs"

internal fun configureStorybookWeb(project: Project, extension: StorybookExtension) {
    val build = project.layout.buildDirectory
    val web = build.dir("storybook/web")
    project.afterEvaluate {
        val generate =
            project.tasks.register("storybookGenerate", StorybookGenerateTask::class.java) { task ->
                task.dependsOn("compileKotlinWasmJs")
                task.catalog.set(build.dir("storybook/catalog"))
                task.packagePrefix.set(extension.packagePrefix)
                task.generated.set(build.dir("storybook/generated"))
                task.web.set(web)
                task.docs.set(extension.docs.orElse(true))
                task.module.set(linked(project).flatMap { it.compilerOptions.moduleName })
            }
        project.tasks
            .matching {
                it.name.startsWith("compileStorybookKotlin") ||
                    it.name == "wasmJsStorybookProcessResources"
            }
            .configureEach { it.dependsOn(generate) }
        val painter = registerPainter(project, web.map { it.dir("painter") })
        val install =
            project.tasks.register("storybookInstall", NpmTask::class.java) { task ->
                task.dependsOn(generate)
                task.args.set(listOf("install", "--no-audit", "--no-fund"))
                task.workingDir.fileProvider(web.map { it.asFile })
                task.inputs.file(web.map { it.file("package.json") })
                task.outputs.file(web.map { it.file("package-lock.json") })
            }
        project.tasks.register("storybookRun", NpmTask::class.java) { task ->
            task.group = STORYBOOK
            task.description = "Opens Storybook in the browser"
            task.dependsOn(install, painter)
            task.args.set(listOf("run", "dev"))
            task.workingDir.fileProvider(web.map { it.asFile })
        }
        project.tasks.register("storybookBuild", NpmTask::class.java) { task ->
            task.group = STORYBOOK
            task.description = "Writes Storybook as a static site"
            task.dependsOn(install, painter)
            task.args.set(listOf("run", "build"))
            task.workingDir.fileProvider(web.map { it.asFile })
        }
    }
}

private fun linked(project: Project) = project.tasks.named(LINK, Kotlin2JsCompile::class.java)

/** What the browser loads: what Kotlin links, the drawing engine of Compose and the page. */
private fun registerPainter(project: Project, into: Provider<Directory>): TaskProvider<Sync> {
    val skiko = skikoRuntime(project)
    val archives = project.serviceOf<ArchiveOperations>()
    return project.tasks.register("storybookPainter", Sync::class.java) { task ->
        task.dependsOn("wasmJsStorybookProcessResources")
        task.from(linked(project).flatMap { it.destinationDirectory })
        task.from(skiko.elements.map { jars -> jars.map { archives.zipTree(it) } }) { copy ->
            copy.include("skiko.mjs", "skiko.wasm")
        }
        task.from(project.layout.buildDirectory.dir("processedResources/wasmJs/storybook"))
        task.into(into)
    }
}

/** Compose only unpacks it for the app and the tests, so the same version is asked for. */
private fun skikoRuntime(project: Project): Configuration =
    project.configurations.create("storybookSkiko") { configuration ->
        configuration.isTransitive = false
        // Skiko publishes it as a variant of its own, that is chosen by these attributes
        configuration.attributes { attributes ->
            attributes.attribute(
                Usage.USAGE_ATTRIBUTE,
                project.objects.named(Usage::class.java, "skiko-runtime"),
            )
            attributes.attribute(KotlinPlatformType.attribute, KotlinPlatformType.wasm)
        }
        configuration.withDependencies { dependencies ->
            val version: String =
                project.configurations
                    .getByName("wasmJsStorybookRuntimeClasspath")
                    .incoming
                    .resolutionResult
                    .allComponents
                    .mapNotNull { it.moduleVersion }
                    .first { it.group == "org.jetbrains.skiko" && it.name == "skiko" }
                    .version
            dependencies.add(
                project.dependencies.create("org.jetbrains.skiko:skiko-wasm-js:$version")
            )
        }
    }
