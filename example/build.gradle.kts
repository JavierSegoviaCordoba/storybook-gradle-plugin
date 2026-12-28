plugins {
    kotlin("multiplatform") version "2.5.0"
    kotlin("plugin.compose") version "2.5.0"
    id("org.jetbrains.compose") version "1.13.0"
    id("com.javiersc.storybook")
}

// The Node plugin adds a repository to the project to download Node, and then Gradle leaves out the
// ones of the settings
repositories {
    mavenCentral()
    google()
}

storybook { //
    docs(false)
    screens(true)
}

kotlin {
    jvm()

    sourceSets {
        commonMain.dependencies {
            implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
        }
    }
}
