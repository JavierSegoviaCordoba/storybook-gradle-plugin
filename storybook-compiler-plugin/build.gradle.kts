import org.jetbrains.kotlin.compiler.plugin.devkit.BetaAndRc

hubdle {
    config {
        analysis()
        documentation { api() }
        explicitApi()
        publishing()
    }
    kotlin {
        compilerPlugin {
            pluginId("com.javiersc.storybook.compiler")
            generatedClassesPackage("com.javiersc.storybook.compiler")
            componentRegistrar("com.javiersc.storybook.compiler.StorybookCompilerPluginRegistrar")
            commandLineProcessor("com.javiersc.storybook.compiler.StorybookCommandLineProcessor")
            cliVersions("2.5.0", betaAndRc = BetaAndRc.NONE)
            companionLibrary(projects.storybookRuntime)
        }
    }
}
