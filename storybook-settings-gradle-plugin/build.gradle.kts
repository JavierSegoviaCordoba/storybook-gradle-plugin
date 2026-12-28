hubdle {
    config {
        analysis()
        documentation { api() }
        explicitApi()
        publishing()
    }
    kotlin {
        jvm {
            features { //
                jvmVersion(JavaVersion.VERSION_17)
            }

            main {
                dependencies {
                    // Only the API of compiler plugins: what `settings.gradle.kts` loads sees
                    // nothing of the projects, and the rest of Kotlin is theirs
                    api(libs.jetbrains.kotlin.gradle.plugin.api)
                }
            }
        }
    }
    gradle {
        plugin {
            gradlePlugin {
                plugins {
                    create("StorybookSettings") {
                        id = "com.javiersc.storybook.settings"
                        displayName = "Storybook settings"
                        description = "Counts the uses of the components in every module"
                        implementationClass =
                            "com.javiersc.storybook.gradle.StorybookSettingsPlugin"
                        tags.set(listOf("storybook", "compose", "multiplatform"))
                    }
                }
            }
        }
    }
}

val writeVersion =
    tasks.register("writeStorybookVersion") {
        val version = provider { project.version.toString() }
        val folder = layout.buildDirectory.dir("generated/version")
        inputs.property("version", version)
        outputs.dir(folder)
        doLast { folder.get().file("storybook-version.txt").asFile.writeText(version.get()) }
    }

tasks.named<Copy>("processResources") { from(writeVersion) }
