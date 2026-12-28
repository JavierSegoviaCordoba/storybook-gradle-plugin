package com.javiersc.storybook.gradle

import com.javiersc.storybook.gradle.internal.StorybookCompilerPlugin
import com.javiersc.storybook.gradle.internal.catalogsOf
import com.javiersc.storybook.gradle.internal.configureStorybookCompilation
import com.javiersc.storybook.gradle.internal.configureStorybookUsage
import com.javiersc.storybook.gradle.internal.configureStorybookWeb
import com.javiersc.storybook.gradle.internal.storybookVersion
import com.javiersc.storybook.gradle.internal.wasmModules
import org.gradle.api.Plugin
import org.gradle.api.Project

public class StorybookPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        val extension = target.extensions.create("storybook", StorybookExtension::class.java)
        val usages = configureStorybookUsage(target)
        target.pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
            target.pluginManager.apply(StorybookCompilerPlugin::class.java)
            val modules = wasmModules(target)
            configureStorybookCompilation(target, storybookVersion, modules)
            configureStorybookWeb(target, extension, usages, catalogsOf(usages, modules))
        }
    }
}
