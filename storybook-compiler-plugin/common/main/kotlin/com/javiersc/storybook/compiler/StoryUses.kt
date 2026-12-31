package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.util.hasAnnotation
import org.jetbrains.kotlin.ir.util.kotlinFqName

/** How many times [file] calls each component or screen, as `{"package.function":times}`. */
@OptIn(UnsafeDuringIrConstructionAPI::class)
internal fun storyUses(file: IrFile): Map<String, String> {
    val uses: MutableMap<String, Int> = sortedMapOf()
    file.visitCalls { call ->
        val function: IrSimpleFunction = call.symbol.owner
        if (function.hasAnnotation(StoryIds.component) || function.hasAnnotation(StoryIds.screen)) {
            uses.merge(function.kotlinFqName.asString(), 1, Int::plus)
        }
    }
    return uses.mapValues { (_, times) -> times.toString() }
}
