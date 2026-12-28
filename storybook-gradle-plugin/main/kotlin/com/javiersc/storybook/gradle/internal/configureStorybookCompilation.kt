package com.javiersc.storybook.gradle.internal

import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.targets.js.dsl.KotlinJsTargetDsl
import org.jetbrains.kotlin.gradle.targets.js.ir.KotlinBrowserJsIr
import org.jetbrains.kotlin.gradle.targets.js.ir.KotlinJsIrCompilation
import org.jetbrains.kotlin.gradle.targets.js.ir.KotlinJsIrTarget
import org.jetbrains.kotlin.gradle.targets.js.ir.WebpackConfigurator
import org.jetbrains.kotlin.gradle.targets.js.webpack.KotlinWebpack

internal const val STORYBOOK = "storybook"

/** A wasm executable of its own, that sees the components without touching the app. */
@OptIn(ExperimentalWasmDsl::class)
internal fun configureStorybookCompilation(project: Project, version: String) {
    val kotlin = project.extensions.getByType(KotlinMultiplatformExtension::class.java)
    project.afterEvaluate {
        val wasm: KotlinJsTargetDsl =
            kotlin.targets.filterIsInstance<KotlinJsIrTarget>().firstOrNull {
                it.name.startsWith("wasm")
            } ?: kotlin.wasmJs()
        wasm.browser()
        val main = wasm.compilations.getByName("main")
        val storybook = wasm.compilations.create(STORYBOOK)
        storybook.associateWith(main)
        wasm.binaries.executable(storybook)
        // Kotlin only packs the main compilation for the browser, so this one is asked for
        (wasm.browser as KotlinBrowserJsIr)
            .subTargetConfigurators
            .withType(WebpackConfigurator::class.java)
            .configureEach { it.setupBuild(storybook as KotlinJsIrCompilation) }
        project.tasks
            .withType(KotlinWebpack::class.java)
            .matching { "Storybook" in it.name }
            .configureEach { it.mainOutputFileName.set("storybook.js") }
        storybook.defaultSourceSet.dependencies {
            implementation("org.jetbrains.kotlinx:kotlinx-browser:0.6.1")
        }
        kotlin.sourceSets.getByName("commonMain").dependencies {
            implementation("com.javiersc.storybook:storybook-runtime:$version")
        }
        val sources = project.layout.buildDirectory.dir("storybook/generated")
        storybook.defaultSourceSet.kotlin.srcDir(sources.map { it.dir("kotlin") })
        storybook.defaultSourceSet.resources.srcDir(sources.map { it.dir("resources") })
    }
}
