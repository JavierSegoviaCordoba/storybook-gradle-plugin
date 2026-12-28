package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.compiler.plugin.AbstractCliOption
import org.jetbrains.kotlin.compiler.plugin.CliOption
import org.jetbrains.kotlin.compiler.plugin.devkit.DevKitCLP
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.config.CompilerConfigurationKey

internal val CatalogKey: CompilerConfigurationKey<String> = CompilerConfigurationKey("catalog")

public class StorybookCommandLineProcessor : DevKitCLP {

    override val pluginOptions: Collection<AbstractCliOption> =
        listOf(CliOption("catalog", "<folder>", "Where the stories are written", required = false))

    override fun processOption(
        option: AbstractCliOption,
        value: String,
        configuration: CompilerConfiguration,
    ) {
        if (option.optionName == "catalog") configuration.put(CatalogKey, value)
    }
}
