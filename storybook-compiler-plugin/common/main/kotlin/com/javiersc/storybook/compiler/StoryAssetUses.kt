package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrParameterKind
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.expressions.IrContainerExpression
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrTypeOperatorCall
import org.jetbrains.kotlin.ir.expressions.IrWhen
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.util.fqNameWhenAvailable
import org.jetbrains.kotlin.ir.util.hasAnnotation
import org.jetbrains.kotlin.ir.util.kotlinFqName

/**
 * Which icons and images [file] passes to each parameter of a component, and how many times, as
 * `{"package.function#parameter":{"package.Object.asset":times}}`.
 */
@OptIn(UnsafeDuringIrConstructionAPI::class)
internal fun storyAssetUses(file: IrFile): Map<String, String> {
    val uses: MutableMap<String, MutableMap<String, Int>> = sortedMapOf()
    file.visitCalls { call ->
        val function: IrSimpleFunction = call.symbol.owner
        if (!function.hasAnnotation(StoryIds.component)) return@visitCalls
        function.parameters.forEachIndexed { index, parameter ->
            if (parameter.kind != IrParameterKind.Regular) return@forEachIndexed
            // An icon inside other content is of that content, not of the parameter
            if (parameter.type.fqName !in ASSET_TYPES) return@forEachIndexed
            val key = "${function.kotlinFqName.asString()}#${parameter.name.asString()}"
            for (value in call.arguments.getOrNull(index)?.values().orEmpty()) {
                val asset: String = (value as? IrCall)?.assetRead() ?: continue
                uses.getOrPut(key) { sortedMapOf() }.merge(asset, 1, Int::plus)
            }
        }
    }
    return uses.mapValues { (_, assets) -> jsonObject(assets.mapValues { "${it.value}" }) }
}

/** What this expression can be worth, as both icons of `if (open) icon.up else icon.down`. */
private fun IrExpression.values(): List<IrExpression> =
    when (this) {
        is IrWhen -> branches.flatMap { it.result.values() }
        is IrContainerExpression -> (statements.lastOrNull() as? IrExpression)?.values().orEmpty()
        is IrTypeOperatorCall -> argument.values()
        else -> listOf(this)
    }

/** The icon or image that this call reads, or null when it is another call. */
@OptIn(UnsafeDuringIrConstructionAPI::class)
private fun IrCall.assetRead(): String? {
    val isAsset: Boolean = symbol.owner.returnType.fqName in ASSET_TYPES
    val property = symbol.owner.correspondingPropertySymbol?.owner?.takeIf { isAsset }
    return property?.fqNameWhenAvailable?.asString()
}

/** The types whose values are chosen among the icons and images of the project. */
internal val ASSET_TYPES: Set<String> = setOf(IMAGE_VECTOR, PAINTER)
