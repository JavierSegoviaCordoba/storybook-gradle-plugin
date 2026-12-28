package com.javiersc.storybook.gradle.internal

import com.github.gradle.node.npm.task.NpmTask
import com.javiersc.storybook.gradle.StorybookExtension
import java.io.File
import org.gradle.api.Project
import org.gradle.api.file.Directory
import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.file.FileCollection
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.TaskProvider
import org.jetbrains.kotlin.gradle.tasks.Kotlin2JsCompile

private const val LINK = "compileStorybookDevelopmentExecutableKotlinWasmJs"
/** Kotlin puts there what it links, the drawing engine of Compose and the resources. */
private const val PACKAGE = "wasmJsStorybookStorybookDevelopmentExecutableCompileSync"

internal fun configureStorybookWeb(
    project: Project,
    extension: StorybookExtension,
    usages: FileCollection,
    modules: FileCollection,
) {
    val build = project.layout.buildDirectory
    val web = build.dir("storybook/web")
    project.afterEvaluate {
        val generate =
            project.tasks.register("storybookGenerate", StorybookGenerateTask::class.java) { task ->
                task.dependsOn("compileKotlinWasmJs")
                task.catalog.set(build.dir("storybook/catalog"))
                task.usages.from(usages)
                task.modules.from(modules)
                task.packagePrefix.set(extension.packagePrefix)
                task.generated.set(build.dir("storybook/generated"))
                task.web.set(web)
                task.docs.set(extension.docs.orElse(true))
                task.components.set(extension.components.orElse(true))
                task.screens.set(extension.screens.orElse(false))
                task.tokens.set(extension.tokens.orElse(true))
                task.module.set(linked(project).flatMap { it.compilerOptions.moduleName })
                task.linked.set(packaged(project).map { it.invariantSeparatorsPath })
            }
        project.tasks
            .matching {
                it.name.startsWith("compileStorybookKotlin") ||
                    it.name == "wasmJsStorybookProcessResources"
            }
            .configureEach { it.dependsOn(generate) }
        val install =
            project.tasks.register("storybookInstall", NpmTask::class.java) { task ->
                task.dependsOn(generate)
                task.args.set(listOf("install", "--no-audit", "--no-fund"))
                task.workingDir.fileProvider(web.map { it.asFile })
                task.inputs.file(web.map { it.file("package.json") })
                task.outputs.file(web.map { it.file("package-lock.json") })
            }
        val painter = registerPainter(project, web, install)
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

/** The folder of the package of the module, whose name is the one Kotlin compiles it with. */
private fun packaged(project: Project): Provider<File> =
    linked(project)
        .flatMap { it.compilerOptions.moduleName }
        .map { module ->
            // Without reaching into the root project, as project isolation asks
            project.isolated.rootProject.projectDirectory
                .dir("build/wasm/packages/$module/kotlin")
                .asFile
        }

/** What the browser loads: Vite packs what Kotlin links, with its libraries of JavaScript. */
private fun registerPainter(
    project: Project,
    web: Provider<Directory>,
    install: TaskProvider<NpmTask>,
): TaskProvider<NpmTask> {
    val resources =
        project.tasks.register("storybookResources", Sync::class.java) { task ->
            // The images and fonts of the module and of its libraries, when it uses Compose ones
            val aggregate = project.tasks.matching { it.name == "wasmJsAggregateResources" }
            task.dependsOn(aggregate)
            task.from(
                project.layout.buildDirectory.dir(
                    "kotlin-multiplatform-resources/aggregated-resources/wasmJs/composeResources"
                )
            )
            // The ones of the modules that are only painted aren't in the list of the above
            task.from(storybookModuleResources(project))
            task.duplicatesStrategy = DuplicatesStrategy.EXCLUDE
            task.into(web.map { it.dir("public/composeResources") })
        }
    return project.tasks.register("storybookPainter", NpmTask::class.java) { task ->
        task.dependsOn(install, resources)
        task.dependsOn(project.tasks.matching { it.name == PACKAGE })
        task.dependsOn(":kotlinWasmNpmInstall")
        task.args.set(listOf("run", "painter"))
        task.workingDir.fileProvider(web.map { it.asFile })
    }
}
