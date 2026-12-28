package com.javiersc.storybook.gradle.internal

import com.javiersc.storybook.gradle.StorybookExtension
import java.io.File
import org.gradle.api.Project
import org.gradle.api.file.Directory
import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.file.FileCollection
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.TaskProvider
import org.jetbrains.kotlin.gradle.targets.wasm.nodejs.WasmNodeJsEnvSpec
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
            registerNpm(project, web, "storybookInstall", "install", "--no-audit", "--no-fund")
        install.configure { task ->
            task.dependsOn(generate)
            task.inputs.file(web.map { it.file("package.json") })
            task.outputs.file(web.map { it.file("package-lock.json") })
        }
        val painter = registerPainter(project, web, install)
        registerNpm(project, web, "storybookRun", "run", "dev").configure { task ->
            task.group = STORYBOOK
            task.description = "Opens Storybook in the browser"
            task.dependsOn(install, painter)
        }
        registerNpm(project, web, "storybookBuild", "run", "build").configure { task ->
            task.group = STORYBOOK
            task.description = "Writes Storybook as a static site"
            task.dependsOn(install, painter)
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
    install: TaskProvider<StorybookNpmTask>,
): TaskProvider<StorybookNpmTask> {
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
    val painter = registerNpm(project, web, "storybookPainter", "run", "painter")
    painter.configure { task ->
        task.dependsOn(install, resources)
        task.dependsOn(project.tasks.matching { it.name == PACKAGE })
        task.dependsOn(":kotlinWasmNpmInstall")
    }
    return painter
}

/** A task that runs npm with the Node that Kotlin downloads for Wasm. */
private fun registerNpm(
    project: Project,
    web: Provider<Directory>,
    name: String,
    vararg arguments: String,
): TaskProvider<StorybookNpmTask> {
    val node = project.extensions.getByType(WasmNodeJsEnvSpec::class.java)
    return project.tasks.register(name, StorybookNpmTask::class.java) { task ->
        task.dependsOn(with(node) { project.nodeJsSetupTaskProvider })
        task.node.set(node.executable)
        task.arguments.set(arguments.toList())
        task.directory.fileProvider(web.map { it.asFile })
    }
}
