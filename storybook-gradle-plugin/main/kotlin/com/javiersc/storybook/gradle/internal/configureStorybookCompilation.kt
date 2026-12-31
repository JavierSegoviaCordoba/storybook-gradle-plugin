package com.javiersc.storybook.gradle.internal

import org.gradle.api.Project
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.TaskProvider
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.targets.js.dsl.KotlinJsBinaryMode
import org.jetbrains.kotlin.gradle.targets.js.ir.JsIrBinary

internal const val STORYBOOK = "storybook"

/**
 * A wasm executable of its own, that sees the components without touching the app.
 *
 * @return what Kotlin links to paint them.
 */
@OptIn(ExperimentalWasmDsl::class)
internal fun configureStorybookCompilation(
    project: Project,
    version: String,
    modules: Provider<List<String>>,
): JsIrBinary {
    val kotlin = project.extensions.getByType(KotlinMultiplatformExtension::class.java)
    // The one of the project, that it can also declare later
    val wasm = kotlin.wasmJs()
    wasm.browser()
    val storybook = wasm.compilations.create(STORYBOOK)
    storybook.associateWith(wasm.compilations.getByName("main"))
    val binaries: List<JsIrBinary> = wasm.binaries.executable(storybook)
    dependOnModules(
        project,
        storybook.defaultSourceSet.implementationConfigurationName,
        modules,
    )
    storybook.defaultSourceSet.dependencies {
        // What the painter itself uses, as the aggregator may have no code of its own
        implementation(StorybookDependencies.composeFoundation)
        implementation(StorybookDependencies.kotlinxBrowser)
    }
    kotlin.sourceSets.getByName("commonMain").dependencies {
        implementation("com.javiersc.storybook:storybook-runtime:$version")
    }
    return binaries.single { it.mode == KotlinJsBinaryMode.DEVELOPMENT }
}

/** Compiles what [generate] writes, which so runs before. */
internal fun compileGenerated(binary: JsIrBinary, generate: TaskProvider<StorybookGenerateTask>) {
    val sources = binary.compilation.defaultSourceSet
    sources.kotlin.srcDir(generate.flatMap { it.painterKotlin })
    sources.resources.srcDir(generate.flatMap { it.painterResources })
}
