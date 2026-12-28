package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.ir.declarations.IrFunction
import org.jetbrains.kotlin.ir.declarations.IrParameterKind
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.expressions.IrConst
import org.jetbrains.kotlin.ir.expressions.IrConstructorCall
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.IrTypeProjection
import org.jetbrains.kotlin.ir.types.classFqName
import org.jetbrains.kotlin.ir.util.hasAnnotation
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

/** The parameters as written, without receivers. */
internal val IrFunction.declared: List<IrValueParameter>
    get() = parameters.filter { it.kind == IrParameterKind.Regular }

@OptIn(UnsafeDuringIrConstructionAPI::class)
internal fun IrConstructorCall.string(name: Name): String? {
    val index: Int = symbol.owner.parameters.indexOfFirst { it.name == name }
    return (arguments.getOrNull(index) as? IrConst)?.value as? String
}

internal val IrType.fqName: String
    get() = classFqName?.asString().orEmpty()

internal val IrType.typeArguments: List<IrType?>
    get() = (this as? IrSimpleType)?.arguments.orEmpty().map { (it as? IrTypeProjection)?.type }

private const val COMPOSABLE_FUNCTION = "androidx.compose.runtime.internal.ComposableFunction"
private val EXTENSION = FqName("kotlin.ExtensionFunctionType")

internal val IrType.isFunctionType: Boolean
    get() = fqName.startsWith("kotlin.Function") || fqName.startsWith(COMPOSABLE_FUNCTION)

internal val IrType.isComposableType: Boolean
    get() = fqName.startsWith(COMPOSABLE_FUNCTION) || hasAnnotation(StoryIds.composable)

internal val IrType.returned: IrType?
    get() = typeArguments.lastOrNull()

internal val IrType.returnsUnit: Boolean
    get() = returned?.fqName == "kotlin.Unit"

/** How many parameters a lambda of this type declares, without its receiver. */
internal val IrType.lambdaParameters: Int
    get() = typeArguments.size - if (hasAnnotation(EXTENSION)) 2 else 1
