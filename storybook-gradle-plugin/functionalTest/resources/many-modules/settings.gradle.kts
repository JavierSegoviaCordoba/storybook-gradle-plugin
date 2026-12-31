pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
    }
}

plugins { id("com.javiersc.storybook.settings") }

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

storybook { aggregator(":storybook") }

include(":cards", ":server", ":storybook")
