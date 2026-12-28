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
                    api(libs.node.gradle.plugin)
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
