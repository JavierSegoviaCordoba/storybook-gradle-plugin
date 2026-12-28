package com.javiersc.storybook.gradle.internal

import com.github.gradle.node.npm.task.NpmTask
import com.javiersc.storybook.gradle.StorybookExtension
import org.gradle.api.Project
import org.gradle.api.tasks.Sync

private const val DISTRIBUTION = "wasmJsBrowserStorybookDevelopmentExecutableDistribution"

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
            }
        project.tasks
            .matching {
                it.name.startsWith("compileStorybookKotlin") ||
                    it.name == "wasmJsStorybookProcessResources"
            }
            .configureEach { it.dependsOn(generate) }
        val painter =
            project.tasks.register("storybookPainter", Sync::class.java) { task ->
                task.from(project.tasks.matching { it.name == DISTRIBUTION })
                task.into(web.map { it.dir("painter") })
            }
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
