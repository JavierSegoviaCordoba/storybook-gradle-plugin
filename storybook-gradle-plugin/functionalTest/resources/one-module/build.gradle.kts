plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
    id("com.javiersc.storybook")
}

kotlin {
    wasmJs { browser() }

    sourceSets.commonMain.dependencies {
        implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
        implementation("org.jetbrains.compose.components:components-resources:1.13.0")
    }
}

storybook { screens(true) }
