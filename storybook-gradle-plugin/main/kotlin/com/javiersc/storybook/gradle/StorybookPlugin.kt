package com.javiersc.storybook.gradle

import com.javiersc.storybook.gradle.internal.StorybookCompilerPlugin
import com.javiersc.storybook.gradle.internal.StorybookInstallTask
import com.javiersc.storybook.gradle.internal.catalogsOf
import com.javiersc.storybook.gradle.internal.compileGenerated
import com.javiersc.storybook.gradle.internal.configureStorybookCompilation
import com.javiersc.storybook.gradle.internal.configureStorybookUsage
import com.javiersc.storybook.gradle.internal.configureStorybookWeb
import com.javiersc.storybook.gradle.internal.registerGenerate
import com.javiersc.storybook.gradle.internal.registerNpm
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
            val binary = configureStorybookCompilation(target, storybookVersion, modules)
            val generate =
                registerGenerate(target, extension, binary, usages, catalogsOf(usages, modules))
            compileGenerated(binary, generate)
            val install = target.registerNpm<StorybookInstallTask>("storybookInstall")
            configureStorybookWeb(target, binary, install)
        }
    }
}
