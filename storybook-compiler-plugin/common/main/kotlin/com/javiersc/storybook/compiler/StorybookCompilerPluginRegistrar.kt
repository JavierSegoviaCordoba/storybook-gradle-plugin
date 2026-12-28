package com.javiersc.storybook.compiler

import java.io.File
import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar.ExtensionStorage
import org.jetbrains.kotlin.compiler.plugin.devkit.DevKitComponentRegistrar
import org.jetbrains.kotlin.config.CompilerConfiguration

/** It only reads, and in IR, so it works when compiling and never in the IDE. */
public class StorybookCompilerPluginRegistrar : DevKitComponentRegistrar {

    override fun ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
        val catalog: String = configuration.get(CatalogKey) ?: return
        IrGenerationExtension.registerExtension(StoryCatalog(File(catalog)))
    }
}
