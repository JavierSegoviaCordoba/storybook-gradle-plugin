package com.javiersc.storybook.gradle.internal

import org.gradle.api.Project
import org.gradle.api.provider.Provider
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.targets.js.dsl.KotlinJsTargetDsl
import org.jetbrains.kotlin.gradle.targets.js.ir.KotlinJsIrTarget

internal const val STORYBOOK = "storybook"

/** A wasm executable of its own, that sees the components without touching the app. */
@OptIn(ExperimentalWasmDsl::class)
internal fun configureStorybookCompilation(
    project: Project,
    version: String,
    modules: Provider<List<String>>,
) {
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
        dependOnModules(
            project,
            storybook.defaultSourceSet.implementationConfigurationName,
            modules,
        )
        storybook.defaultSourceSet.dependencies {
            // What the painter itself uses, as the aggregator may have no code of its own
            implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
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
