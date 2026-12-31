package com.javiersc.storybook.compiler

import com.javiersc.storybook.compiler.runners.AbstractCatalogTest
import org.jetbrains.kotlin.compiler.plugin.devkit.generateDevKitTestsWithJUnit5

public fun main(): Unit = generateDevKitTestsWithJUnit5 {
    testClass<AbstractCatalogTest> { model("catalog") }
}
