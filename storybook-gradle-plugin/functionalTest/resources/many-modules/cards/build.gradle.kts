plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

kotlin {
    wasmJs { browser() }

    sourceSets.commonMain.dependencies {
        implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
    }
}
