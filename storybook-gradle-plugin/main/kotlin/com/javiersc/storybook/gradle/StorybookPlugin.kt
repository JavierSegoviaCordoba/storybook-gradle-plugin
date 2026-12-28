package com.javiersc.storybook.gradle

import com.github.gradle.node.NodeExtension
import com.javiersc.storybook.gradle.internal.StorybookCompilerPlugin
import com.javiersc.storybook.gradle.internal.catalogsOf
import com.javiersc.storybook.gradle.internal.configureStorybookCompilation
import com.javiersc.storybook.gradle.internal.configureStorybookUsage
import com.javiersc.storybook.gradle.internal.configureStorybookWeb
import com.javiersc.storybook.gradle.internal.storybookVersion
import com.javiersc.storybook.gradle.internal.wasmModules
import org.gradle.api.Plugin
import org.gradle.api.Project

private const val NODE = "24.13.1"

public class StorybookPlugin : Plugin<Project> {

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
            target.pluginManager.apply(StorybookCompilerPlugin::class.java)
            val modules = wasmModules(target)
            configureStorybookCompilation(target, storybookVersion, modules)
            configureStorybookWeb(target, extension, usages, catalogsOf(usages, modules))
        }
    }
}
