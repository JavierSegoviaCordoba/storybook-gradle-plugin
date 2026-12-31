package com.javiersc.storybook.gradle.internal

import java.util.Properties

/** The libraries of the painter, with the versions of the catalog of this build. */
internal object StorybookDependencies {

    private val written: Properties by lazy {
        val file =
            StorybookDependencies::class.java.getResource("/storybook/dependencies.properties")
        Properties().apply { checkNotNull(file).openStream().use(::load) }
    }

    val composeFoundation: String
        get() = written.getProperty("compose-foundation")

    val kotlinxBrowser: String
        get() = written.getProperty("kotlinx-browser")
}
