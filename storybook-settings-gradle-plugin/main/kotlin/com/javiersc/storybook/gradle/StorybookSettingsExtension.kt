package com.javiersc.storybook.gradle

import org.gradle.api.provider.Property

/** `storybook { … }` in `settings.gradle.kts`. */
public abstract class StorybookSettingsExtension {

    /** The path of the project where everything is put together, the root one by default. */
    public abstract val aggregator: Property<String>

    public fun aggregator(path: String) {
        aggregator.set(path)
    }
}
