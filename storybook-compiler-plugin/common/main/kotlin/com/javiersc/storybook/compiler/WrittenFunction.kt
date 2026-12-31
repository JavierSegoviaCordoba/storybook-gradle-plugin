package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.KtSourceElement
import org.jetbrains.kotlin.fir.backend.FirMetadataSource
import org.jetbrains.kotlin.fir.declarations.FirFunction
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.text

/** A function as its file has it. */
internal data class WrittenFunction(val code: String, val kdoc: Kdoc)

/** What the compiler parsed as this function, with its KDoc and its annotations. */
internal val IrSimpleFunction.written: WrittenFunction
    get() {
        val function: FirFunction? = (metadata as? FirMetadataSource.Function)?.fir
        val source: KtSourceElement? = function?.source
        val code: String = source.text?.toString().orEmpty()
        return WrittenFunction(code, kdocOf(documentation(function, source, code)))
    }

/**
 * The KDoc is the first thing of a function, before its annotations, whose place the compiler
 * gives. Its own tokens can't be asked for here: they are of classes that the compiler of Gradle
 * renames.
 */
private fun documentation(function: FirFunction?, source: KtSourceElement?, code: String): String {
    val annotation: Int? = function?.annotations?.mapNotNull { it.source?.startOffset }?.minOrNull()
    if (source == null || annotation == null) return ""
    val before: String = code.substring(0, (annotation - source.startOffset).coerceAtLeast(0))
    if (!before.startsWith("/**")) return ""
    return before.substring(0, before.indexOf("*/") + 2)
}
