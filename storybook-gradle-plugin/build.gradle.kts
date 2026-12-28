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
                    api(libs.jetbrains.kotlin.gradle.plugin)
                    api(libs.node.gradle.plugin)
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

val writeVersion =
    tasks.register("writeStorybookVersion") {
        val version = provider { project.version.toString() }
        val folder = layout.buildDirectory.dir("generated/version")
        inputs.property("version", version)
        outputs.dir(folder)
        doLast { folder.get().file("storybook-version.txt").asFile.writeText(version.get()) }
    }

tasks.named<Copy>("processResources") { from(writeVersion) }
