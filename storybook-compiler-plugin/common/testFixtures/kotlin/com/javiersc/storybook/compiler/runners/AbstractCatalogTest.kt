package com.javiersc.storybook.compiler.runners

import com.javiersc.storybook.compiler.StoryCatalog
import java.io.File
import kotlin.io.path.createTempDirectory
import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar.ExtensionStorage
import org.jetbrains.kotlin.compiler.plugin.devkit.DevKitComponentRegistrar
import org.jetbrains.kotlin.compiler.plugin.devkit.runners.DevKitJvmBoxTest
import org.jetbrains.kotlin.compiler.plugin.devkit.services.configurePlugin
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.test.builders.irHandlersStep
import org.jetbrains.kotlin.test.directives.CodegenTestDirectives.DUMP_IR
import org.jetbrains.kotlin.test.directives.FirDiagnosticsDirectives.FIR_DUMP

/** Compiles a file of `common/test/data` and compares the catalog with the `.json` next to it. */
public open class AbstractCatalogTest private constructor(catalog: File) :
    DevKitJvmBoxTest({
        configurePlugin(CatalogRegistrar(catalog))
        defaultDirectives {
            -DUMP_IR
            -FIR_DUMP
        }
        irHandlersStep { useHandlers({ CatalogHandler(it, catalog) }) }
    }) {

    public constructor() : this(createTempDirectory("catalog").toFile())
}

private class CatalogRegistrar(private val catalog: File) : DevKitComponentRegistrar {

    override fun ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
        IrGenerationExtension.registerExtension(StoryCatalog(catalog))
    }
}
