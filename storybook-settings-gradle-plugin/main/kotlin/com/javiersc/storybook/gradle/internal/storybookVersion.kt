package com.javiersc.storybook.gradle.internal

/** Apart from what uses Kotlin, as it is read where Kotlin may not be. */
public val storybookVersion: String
    get() = object {}.javaClass.getResource("/storybook-version.txt")!!.readText().trim()
