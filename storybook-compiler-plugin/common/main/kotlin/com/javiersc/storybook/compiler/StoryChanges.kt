package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.getClass

/**
 * The parameter of [function] whose new value [callback] gives, or empty: as in Compose,
 * `onCheckedChange: (Boolean) -> Unit` is what changes `checked: Boolean`.
 */
internal fun changedBy(function: IrSimpleFunction, callback: IrValueParameter): String {
    val type: IrType = callback.type
    if (!type.isFunctionType || type.isComposableType || type.lambdaParameters != 1) return ""
    val given: IrType = type.typeArguments.first() ?: return ""
    if (!given.isWrittenAsText) return ""
    return function.declared
        .map { it to it.name.asString() }
        .firstOrNull { (parameter, name) ->
            callback.name.asString() == "on${name.replaceFirstChar(Char::uppercaseChar)}Change" &&
                parameter.type.fqName == given.fqName
        }
        ?.second
        .orEmpty()
}

/** Whether its values travel as a text to the control of Storybook. */
private val IrType.isWrittenAsText: Boolean
    get() = fqName in TEXTS || getClass()?.kind == ClassKind.ENUM_CLASS

private val TEXTS: Set<String> =
    setOf("kotlin.String", "kotlin.Boolean", "kotlin.Int", "kotlin.Float", "kotlin.Double")
