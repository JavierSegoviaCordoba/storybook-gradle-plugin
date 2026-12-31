package com.javiersc.storybook.gradle.internal

import org.gradle.api.Project
import org.gradle.api.provider.Provider
import org.jetbrains.kotlin.gradle.plugin.FilesSubpluginOption
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilation
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilerPluginSupportPlugin
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import org.jetbrains.kotlin.gradle.plugin.KotlinTargetsContainer
import org.jetbrains.kotlin.gradle.plugin.SubpluginArtifact
import org.jetbrains.kotlin.gradle.plugin.SubpluginOption

/**
 * Makes the compiler read the stories and the uses in one compilation of the module. Public only
 * for the plugin of the aggregator.
 */
public class StorybookCompilerPlugin : KotlinCompilerPluginSupportPlugin {

    public override fun apply(target: Project): Unit = Unit

    public override fun isApplicable(kotlinCompilation: KotlinCompilation<*>): Boolean =
        kotlinCompilation == read(kotlinCompilation.target.project)

    public override fun applyToCompilation(
        kotlinCompilation: KotlinCompilation<*>
    ): Provider<List<SubpluginOption>> {
        val project: Project = kotlinCompilation.target.project
        val catalog = project.layout.buildDirectory.dir("storybook/catalog").get().asFile
        kotlinCompilation.compileTaskProvider.configure { task ->
            task.outputs.dir(catalog).withPropertyName("storybookCatalog")
            // Compose rewrites the signatures and defaults of the composables, which are read
            // before
            task.compilerOptions.freeCompilerArgs.add(
                "-Xcompiler-plugin-order=${getCompilerPluginId()}>$COMPOSE"
            )
            task.doLast("removeOldStories", RemoveOldStories(catalog))
        }
        // The folder is not a part of what is compiled, so it is out of the key of the cache
        return project.provider { listOf(FilesSubpluginOption("catalog", listOf(catalog))) }
    }

    public override fun getCompilerPluginId(): String = "com.javiersc.storybook.compiler"

    public override fun getPluginArtifact(): SubpluginArtifact =
        SubpluginArtifact("com.javiersc.storybook", "storybook-compiler-plugin", storybookVersion)
}

/**
 * The compilation that is read: the code of the others is mostly the same one. The web one if there
 * is, as Storybook builds that one anyway.
 */
internal fun read(project: Project): KotlinCompilation<*>? {
    // Only what the API of compiler plugins has, so it is there when `settings` loads this
    val container =
        project.extensions.findByName("kotlin") as? KotlinTargetsContainer ?: return null
    val targets = container.targets.filter { it.platformType != KotlinPlatformType.common }
    val preferred = listOf(KotlinPlatformType.wasm, KotlinPlatformType.jvm)
    val target =
        preferred.firstNotNullOfOrNull { type -> targets.firstOrNull { it.platformType == type } }
            ?: targets.firstOrNull()
    return target?.compilations?.let {
        it.findByName(KotlinCompilation.MAIN_COMPILATION_NAME) ?: it.findByName("release")
    }
}

private const val COMPOSE = "androidx.compose.compiler.plugins.kotlin"
