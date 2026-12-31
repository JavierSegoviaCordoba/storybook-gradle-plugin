pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        google()
        maven(url = file(providers.gradleProperty("pluginUnderTestRepository").get())) {
            name = "pluginUnderTest"
        }
    }
}

rootProject.name = "orders"
