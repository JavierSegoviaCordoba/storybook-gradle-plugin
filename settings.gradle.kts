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
    // `example` is a build of its own, that includes this one: it can't be a module of it
    autoInclude { enabled(false) }
    coverage()
}

include(
    ":storybook-compiler-plugin",
    ":storybook-gradle-plugin",
    ":storybook-runtime",
    ":storybook-settings-gradle-plugin",
)
