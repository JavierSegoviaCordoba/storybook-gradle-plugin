package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.util.classIdOrFail
import org.jetbrains.kotlin.ir.util.kotlinFqName
import org.jetbrains.kotlin.name.render

/** This text as a literal of Kotlin. */
internal fun String.kotlinLiteral(): String = buildString {
    append('"')
    for (char in this@kotlinLiteral) {
        when {
            char == '"' || char == '\\' || char == '$' -> append('\\').append(char)
            char < ' ' -> append(char.unicodeEscape())
            else -> append(char)
        }
    }
    append('"')
}

/** How any file of Kotlin names this class, with backticks where they are needed. */
internal val IrClass.kotlinName: String
    get() = kotlinFqName.render()

/** Its name without the package, as `Outer.Inner`, which is how the code that imports it reads. */
internal val IrClass.shortName: String
    get() = classIdOrFail.relativeClassName.render()
