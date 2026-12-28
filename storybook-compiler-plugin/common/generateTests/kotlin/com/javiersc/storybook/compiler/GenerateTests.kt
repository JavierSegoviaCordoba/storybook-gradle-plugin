package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.compiler.plugin.devkit.generateDevKitTestsWithJUnit5

// The devkit runs it when the project builds; its tests are still to be written
public fun main(): Unit = generateDevKitTestsWithJUnit5 {}
