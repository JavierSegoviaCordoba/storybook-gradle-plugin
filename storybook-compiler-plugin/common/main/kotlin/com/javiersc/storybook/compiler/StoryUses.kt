package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.util.hasAnnotation
import org.jetbrains.kotlin.ir.util.kotlinFqName
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.ir.visitors.acceptVoid

/** How many times [file] calls each component or screen, as `"package.function":times`. */
internal fun storyUses(file: IrFile): List<String> {
    val uses: MutableMap<String, Int> = sortedMapOf()
    file.acceptVoid(
        object : IrVisitorVoid() {
            override fun visitElement(element: IrElement) {
                element.acceptChildrenVoid(this)
            }

            override fun visitCall(expression: IrCall) {
                val function: IrSimpleFunction = expression.symbol.owner
                if (
                    function.hasAnnotation(StoryIds.component) ||
                        function.hasAnnotation(StoryIds.screen)
                ) {
                    uses.merge(function.kotlinFqName.asString(), 1, Int::plus)
                }
                visitElement(expression)
            }
        }
    )
    return uses.map { (function, times) -> "${function.json()}:$times" }
}
