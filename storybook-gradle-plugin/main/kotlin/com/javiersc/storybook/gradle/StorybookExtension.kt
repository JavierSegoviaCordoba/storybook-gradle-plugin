package com.javiersc.storybook.gradle

import org.gradle.api.provider.Property

/** `storybook { … }` */
public abstract class StorybookExtension {

    /** What the folders of Storybook leave out of the packages, the common prefix by default. */
    public abstract val packagePrefix: Property<String>

    /** A page of documentation per component, that Storybook writes by itself. On by default. */
    public abstract val docs: Property<Boolean>

    /** The functions with `@StoryComponent`. On by default. */
    public abstract val components: Property<Boolean>

    /** The functions with `@StoryScreen`. Off by default. */
    public abstract val screens: Property<Boolean>

    public fun components(enabled: Boolean) {
        components.set(enabled)
    }

    public fun screens(enabled: Boolean) {
        screens.set(enabled)
    }

    /** A page per group of tokens of the theme, as its colors. On by default. */
    public abstract val tokens: Property<Boolean>

    public fun tokens(enabled: Boolean) {
        tokens.set(enabled)
    }

    public fun docs(enabled: Boolean) {
        docs.set(enabled)
    }

    public fun removePackagePrefix(prefix: String) {
        packagePrefix.set(prefix)
    }
}
