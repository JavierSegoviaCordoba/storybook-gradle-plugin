package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.isUnit
import org.jetbrains.kotlin.ir.util.kotlinFqName
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.render

/** The functions without parameters that `@StoryValue(from)` names, wherever they are compiled. */
internal class StoryProviders(
    private val finder: DeclarationFinder,
    private val report: Report,
) {

    /** The Kotlin of what [from], of the package of [function], gives to [parameter]. */
    @OptIn(UnsafeDuringIrConstructionAPI::class)
    fun sample(function: IrSimpleFunction, parameter: IrValueParameter, from: String): String? {
        val packageName = function.kotlinFqName.parent()
        val provider: IrSimpleFunction? =
            if (!Name.isValidIdentifier(from)) null
            else
                finder
                    .findFunctions(CallableId(packageName, Name.identifier(from)))
                    .map { it.owner }
                    .firstOrNull {
                        it.parameters.isEmpty() && it.visibility != DescriptorVisibilities.PRIVATE
                    }
        if (provider == null) {
            report(
                "Parameter '${parameter.name}': there is no function '$from' without parameters, " +
                    "not private, in its package."
            )
            return null
        }
        return call(provider, parameter.type)
    }

    private fun call(provider: IrSimpleFunction, type: IrType): String {
        val call = "${provider.kotlinFqName.render()}()"
        val draws: Boolean = type.isFunctionType && provider.returnType.isUnit()
        return if (draws) type.lambda(call) else call
    }
}

/** A lambda of this type, that ignores what it receives and runs [body]. */
internal fun IrType.lambda(body: String): String {
    val count: Int = lambdaParameters
    val ignored: String = if (count > 1) List(count) { "_" }.joinToString() + " -> " else ""
    return "{ $ignored$body }"
}
