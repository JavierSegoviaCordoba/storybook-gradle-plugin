package com.javiersc.storybook.gradle.internal

import com.javiersc.storybook.gradle.StorybookExtension
import org.gradle.api.Project
import org.gradle.api.file.Directory
import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.file.FileCollection
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.TaskProvider
import org.jetbrains.kotlin.gradle.targets.js.ir.JsIrBinary
import org.jetbrains.kotlin.gradle.targets.js.npm.npmProject
import org.jetbrains.kotlin.gradle.targets.wasm.nodejs.WasmNodeJsEnvSpec

/** The tasks of Storybook, each one with a folder of its own inside the one of npm. */
internal fun configureStorybookWeb(
    project: Project,
    binary: JsIrBinary,
    install: TaskProvider<StorybookInstallTask>,
) {
    val painter = registerPainter(project, binary, install)
    project.registerNpm<StorybookNpmTask>("storybookRun") { task ->
        task.group = STORYBOOK
        task.description = "Opens Storybook in the browser"
        task.arguments.set(listOf("run", "dev"))
        task.dependsOn(install, painter)
    }
    project.registerNpm<StorybookNpmTask>("storybookBuild") { task ->
        task.group = STORYBOOK
        task.description = "Writes Storybook as a static site"
        task.arguments.set(listOf("run", "build"))
        task.dependsOn(install, painter)
    }
}

internal fun registerGenerate(
    project: Project,
    extension: StorybookExtension,
    binary: JsIrBinary,
    usages: FileCollection,
    modules: FileCollection,
): TaskProvider<StorybookGenerateTask> =
    project.tasks.register("storybookGenerate", StorybookGenerateTask::class.java) { task ->
        val build = project.layout.buildDirectory
        // It writes the catalog
        task.dependsOn(binary.target.compilations.named("main").map { it.compileTaskProvider })
        task.catalog.set(build.dir("storybook/catalog"))
        task.usages.from(usages)
        task.modules.from(modules)
        task.packagePrefix.set(extension.packagePrefix)
        task.painterKotlin.set(build.dir("storybook/generated/kotlin"))
        task.painterResources.set(build.dir("storybook/generated/resources"))
        task.web.set(project.storybookWeb.map { it.dir("source") })
        task.docs.set(extension.docs.orElse(true))
        task.components.set(extension.components.orElse(true))
        task.screens.set(extension.screens.orElse(false))
        task.tokens.set(extension.tokens.orElse(true))
        task.linkedFile.set(binary.mainFileName)
        task.linkedFolder.set(
            binary.compilation.npmProject.dist.map { it.asFile.invariantSeparatorsPath }
        )
    }

/** What the browser loads: Vite packs what Kotlin links, with its libraries of JavaScript. */
private fun registerPainter(
    project: Project,
    binary: JsIrBinary,
    install: TaskProvider<StorybookInstallTask>,
): TaskProvider<StorybookNpmTask> {
    val resources =
        project.tasks.register("storybookResources", Sync::class.java) { task ->
            // The images and fonts of the module and of its libraries, when it uses Compose ones
            task.dependsOn(composeResourcesTask(project))
            task.from(composeResources(project))
            // The ones of the modules that are only painted aren't in the list of the above
            task.from(storybookModuleResources(project))
            task.duplicatesStrategy = DuplicatesStrategy.EXCLUDE
            task.into(project.storybookWeb.map { it.dir("public/composeResources") })
        }
    return project.registerNpm<StorybookNpmTask>("storybookPainter") { task ->
        task.arguments.set(listOf("run", "painter"))
        // Kotlin puts there what it links, the drawing engine of Compose and the resources
        task.dependsOn(install, resources, binary.linkSyncTask)
        task.dependsOn(binary.compilation.npmProject.nodeJsRoot.npmInstallTaskProvider)
    }
}

internal val Project.storybookWeb: Provider<Directory>
    get() = layout.buildDirectory.dir("storybook/web")

/** A task that runs npm with the Node that Kotlin downloads for Wasm. */
internal inline fun <reified T : StorybookNpmTask> Project.registerNpm(
    name: String,
    crossinline configure: (T) -> Unit = {},
): TaskProvider<T> {
    val node = extensions.getByType(WasmNodeJsEnvSpec::class.java)
    return tasks.register(name, T::class.java) { task ->
        task.dependsOn(with(node) { nodeJsSetupTaskProvider })
        task.node.set(node.executable)
        task.directory.set(storybookWeb)
        configure(task)
    }
}
