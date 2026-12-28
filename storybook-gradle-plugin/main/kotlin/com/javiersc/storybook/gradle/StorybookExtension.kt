package com.javiersc.storybook.gradle

import org.gradle.api.provider.Property

/** `storybook { … }` */
public abstract class StorybookExtension {

    /** What the folders of Storybook leave out of the packages, the common prefix by default. */
    public abstract val packagePrefix: Property<String>

    public fun removePackagePrefix(prefix: String) {
        packagePrefix.set(prefix)
    }
}
