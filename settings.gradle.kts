pluginManagement {
    val hubdleVersion: String =
        file("$rootDir/gradle/libs.versions.toml")
            .readLines()
            .first { it.contains("hubdle") }
            .split("\"")[1]

    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
    }

    plugins {
        id("com.javiersc.hubdle") version hubdleVersion
    }
}

plugins {
    id("com.javiersc.hubdle")
}

hubdleSettings {
    coverage()
}

include(
    ":storybook-compiler-plugin",
    ":storybook-gradle-plugin",
    ":storybook-runtime",
    ":storybook-settings-gradle-plugin",
)
