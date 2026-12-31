hubdle {
    config {
        analysis()
        documentation { api() }
        explicitApi()
        publishing()
    }
    kotlin {
        jvm {
            features {
                jvmVersion(JavaVersion.VERSION_17)
                kotest()
            }

            main {
                dependencies {
                    api(project(":storybook-settings-gradle-plugin"))
                    // The one of the project that applies it, never one of its own
                    compileOnly(libs.jetbrains.kotlin.gradle.plugin)
                }
            }

            test {
                dependencies { //
                    implementation(libs.jetbrains.kotlin.gradle.plugin)
                }
            }
        }
    }
    gradle {
        plugin {
            gradlePlugin {
                plugins {
                    create("Storybook") {
                        id = "com.javiersc.storybook"
                        displayName = "Storybook"
                        description = "Puts Compose Multiplatform components in Storybook"
                        implementationClass = "com.javiersc.storybook.gradle.StorybookPlugin"
                        tags.set(listOf("storybook", "compose", "multiplatform"))
                    }
                }
            }
        }
    }
}

// The painter is compiled in the project that applies the plugin, with these versions
val writeDependencies =
    tasks.register<WriteProperties>("writeStorybookDependencies") {
        destinationFile = layout.buildDirectory.file("generated/dependencies/dependencies.properties")
        property("compose-foundation", libs.jetbrains.compose.foundation.map { "$it" })
        property("kotlinx-browser", libs.jetbrains.kotlinx.browser.map { "$it" })
    }

tasks.named<Copy>("processResources") { from(writeDependencies) { into("storybook") } }

// The functional tests apply the plugins of Kotlin and Compose, which are of the project
val pluginUnderTestClasspath: Configuration by configurations.creating

dependencies {
    pluginUnderTestClasspath(libs.jetbrains.compose.gradle.plugin)
    pluginUnderTestClasspath(libs.jetbrains.kotlin.compose.compiler.gradle.plugin)
    pluginUnderTestClasspath(libs.jetbrains.kotlin.gradle.plugin)
}

tasks.withType<PluginUnderTestMetadata>().configureEach { //
    pluginClasspath.from(pluginUnderTestClasspath)
}

// The functional tests resolve what the plugin adds by its coordinates, so it is published for them
val functionalTestRepositoryProjects: Configuration by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = false
}

dependencies {
    functionalTestRepositoryProjects(projects.storybookCompilerPlugin)
    functionalTestRepositoryProjects(projects.storybookRuntime)
}

gradleTestKitSupport { //
    withClasspaths(functionalTestRepositoryProjects.name)
}
