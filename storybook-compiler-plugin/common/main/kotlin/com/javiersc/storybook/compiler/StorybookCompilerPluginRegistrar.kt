package com.javiersc.storybook.compiler

import java.io.File
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar.ExtensionStorage
import org.jetbrains.kotlin.compiler.plugin.devkit.DevKitComponentRegistrar
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.DeclarationCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirFileChecker
import org.jetbrains.kotlin.fir.analysis.extensions.FirAdditionalCheckersExtension
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrar
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrarAdapter

public class StorybookCompilerPluginRegistrar : DevKitComponentRegistrar {

    override fun ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
        val catalog: String = configuration.get(CatalogKey) ?: return
        FirExtensionRegistrarAdapter.registerExtension(StorybookFir(File(catalog)))
    }
}

private class StorybookFir(private val catalog: File) : FirExtensionRegistrar() {
    override fun ExtensionRegistrarContext.configurePlugin() {
        +FirAdditionalCheckersExtension.Factory { session -> StorybookCheckers(session, catalog) }
        registerDiagnosticContainers(StoryError)
    }
}

private class StorybookCheckers(session: FirSession, catalog: File) :
    FirAdditionalCheckersExtension(session) {
    override val declarationCheckers: DeclarationCheckers =
        object : DeclarationCheckers() {
            override val fileCheckers: Set<FirFileChecker> = setOf(StoryFileChecker(catalog))
        }
}
