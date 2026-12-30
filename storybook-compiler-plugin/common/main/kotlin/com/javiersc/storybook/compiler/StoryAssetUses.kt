package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrParameterKind
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.types.classFqName
import org.jetbrains.kotlin.ir.util.fqNameWhenAvailable
import org.jetbrains.kotlin.ir.util.hasAnnotation
import org.jetbrains.kotlin.ir.util.kotlinFqName
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.ir.visitors.acceptVoid

/**
 * Which icons and images [file] passes to each parameter of a component, and how many times, as
 * `"package.function#parameter":{"package.Object.asset":times}`.
 */
@OptIn(UnsafeDuringIrConstructionAPI::class)
internal fun storyAssetUses(file: IrFile): List<String> {
    val uses: MutableMap<String, MutableMap<String, Int>> = sortedMapOf()
    file.visitCalls { call ->
        val function: IrSimpleFunction = call.symbol.owner
        if (!function.hasAnnotation(StoryIds.component)) return@visitCalls
        function.parameters.forEachIndexed { index, parameter ->
            if (parameter.kind != IrParameterKind.Regular) return@forEachIndexed
            // What is chosen inside the argument, as in `if (open) icon.up else icon.down`
            call.arguments.getOrNull(index)?.visitCalls { read ->
                val asset: String = read.assetRead() ?: return@visitCalls
                val key = "${function.kotlinFqName.asString()}#${parameter.name.asString()}"
                uses.getOrPut(key) { sortedMapOf() }.merge(asset, 1, Int::plus)
            }
        }
    }
    return uses.map { (parameter, assets) ->
        val counted: String = assets.entries.joinToString(",") { "${it.key.json()}:${it.value}" }
        "${parameter.json()}:{$counted}"
    }
}

/** The icon or image that this call reads, or null when it is another call. */
@OptIn(UnsafeDuringIrConstructionAPI::class)
private fun IrCall.assetRead(): String? {
    val type: String? = symbol.owner.returnType.classFqName?.asString()
    val isAsset: Boolean = type == IMAGE_VECTOR || type == PAINTER
    val property = symbol.owner.correspondingPropertySymbol?.owner?.takeIf { isAsset }
    return property?.fqNameWhenAvailable?.asString()
}

private fun IrElement.visitCalls(visit: (IrCall) -> Unit) {
    acceptVoid(
        object : IrVisitorVoid() {
            override fun visitElement(element: IrElement) {
                element.acceptChildrenVoid(this)
            }

            override fun visitCall(expression: IrCall) {
                visit(expression)
                visitElement(expression)
            }
        }
    )
}
