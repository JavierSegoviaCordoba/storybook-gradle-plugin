package com.javiersc.storybook.gradle

import com.github.gradle.node.NodeExtension
import com.javiersc.storybook.gradle.internal.configureStorybookCompilation
import com.javiersc.storybook.gradle.internal.configureStorybookUsage
import com.javiersc.storybook.gradle.internal.configureStorybookWeb
import java.io.File
import org.gradle.api.Project
import org.gradle.api.provider.Provider
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilation
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilerPluginSupportPlugin
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import org.jetbrains.kotlin.gradle.plugin.SubpluginArtifact
import org.jetbrains.kotlin.gradle.plugin.SubpluginOption

private const val NODE = "24.13.1"

public class StorybookPlugin : KotlinCompilerPluginSupportPlugin {

    override fun apply(target: Project) {
        val extension = target.extensions.create("storybook", StorybookExtension::class.java)
        target.pluginManager.apply("com.github.node-gradle.node")
        // Its own Node, so nothing has to be installed; `node { … }` still decides
        target.extensions.configure(NodeExtension::class.java) { node ->
            node.download.convention(true)
            node.version.convention(NODE)
        }
        val usages = configureStorybookUsage(target)
        target.pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
            configureStorybookCompilation(target, version)
            configureStorybookWeb(target, extension, usages)
        }
    }

    override fun isApplicable(kotlinCompilation: KotlinCompilation<*>): Boolean =
        kotlinCompilation.platformType == KotlinPlatformType.wasm &&
            kotlinCompilation.name == KotlinCompilation.MAIN_COMPILATION_NAME

    override fun applyToCompilation(
        kotlinCompilation: KotlinCompilation<*>
    ): Provider<List<SubpluginOption>> {
        val project: Project = kotlinCompilation.target.project
        val catalog: File = project.layout.buildDirectory.dir("storybook/catalog").get().asFile
        kotlinCompilation.compileTaskProvider.configure { task ->
            task.outputs.dir(catalog).withPropertyName("storybookCatalog")
            // Compose rewrites the signatures and defaults of the composables, which are read
            // before
            task.compilerOptions.freeCompilerArgs.add(
                "-Xcompiler-plugin-order=${getCompilerPluginId()}>$COMPOSE"
            )
        }
        return project.provider { listOf(SubpluginOption("catalog", catalog.absolutePath)) }
    }

    override fun getCompilerPluginId(): String = "com.javiersc.storybook.compiler"

    override fun getPluginArtifact(): SubpluginArtifact =
        SubpluginArtifact("com.javiersc.storybook", "storybook-compiler-plugin", version)

    private val version: String
        get() = javaClass.getResource("/storybook-version.txt")!!.readText().trim()
}

private const val COMPOSE = "androidx.compose.compiler.plugins.kotlin"
