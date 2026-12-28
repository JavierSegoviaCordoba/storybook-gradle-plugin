package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrEnumEntry
import org.jetbrains.kotlin.ir.symbols.IrTypeParameterSymbol
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classifierOrNull
import org.jetbrains.kotlin.ir.types.getClass
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.util.kotlinFqName
import org.jetbrains.kotlin.ir.util.primaryConstructor

private const val LIST_SIZE = 3

/** The Kotlin of a value of each type, for what has no control. */
@OptIn(UnsafeDuringIrConstructionAPI::class)
internal class StorySamples {

    private fun lambda(type: IrType, body: String): String {
        val count: Int = type.lambdaParameters
        val ignored: String = if (count > 1) List(count) { "_" }.joinToString() + " -> " else ""
        return "{ $ignored$body }"
    }

    fun of(type: IrType, name: String): String? =
        when {
            type.isFunctionType && type.returnsUnit ->
                lambda(type, if (type.isComposableType) "Slot(\"$name\")" else "")
            type.isFunctionType -> type.returned?.let { of(it, name) }?.let { lambda(type, it) }
            type.isMarkedNullable() -> "null"
            else -> plain(type, name)
        }

    /** The sample of a picture, also when it may be absent. */
    fun picture(type: IrType): String? = plain(type, "")

    fun entries(owner: IrClass): List<String> =
        owner.declarations.filterIsInstance<IrEnumEntry>().map { it.name.asString() }

    /** Each case of a sealed type that can be written, with its Kotlin. */
    fun sealed(owner: IrClass): Map<String, String> =
        owner.sealedSubclasses
            .mapNotNull { symbol ->
                construct(symbol.owner)?.let { symbol.owner.name.asString() to it }
            }
            .toMap()

    private fun plain(type: IrType, name: String): String? =
        when (type.fqName) {
            "kotlin.String" -> "\"$name\""
            "kotlin.Boolean" -> "false"
            "kotlin.Int" -> "0"
            "kotlin.Float" -> "0f"
            "kotlin.Double" -> "0.0"
            "androidx.compose.ui.graphics.vector.ImageVector" -> "sampleIcon"
            "androidx.compose.ui.graphics.painter.Painter" -> "samplePicture"
            "kotlin.collections.List" -> list(type, name)
            else -> type.getClass()?.let(::of)
        }

    /** A list with a few items, so that it looks like one. */
    private fun list(type: IrType, name: String): String? {
        val element: IrType = type.typeArguments.singleOrNull() ?: return null
        // What the items of a generic list are is up to whoever uses it: texts serve
        val generic: Boolean = element.classifierOrNull is IrTypeParameterSymbol
        val items: List<String?> =
            List(LIST_SIZE) { index ->
                if (generic) "\"$name ${index + 1}\"" else of(element, name)
            }
        return if (null in items) null else "listOf(${items.joinToString()})"
    }

    private fun of(owner: IrClass): String? {
        val name: String = owner.kotlinFqName.asString()
        return when {
            owner.kind == ClassKind.ENUM_CLASS -> entries(owner).firstOrNull()?.let { "$name.$it" }
            owner.modality == Modality.SEALED -> sealed(owner).values.firstOrNull()
            owner.kind == ClassKind.OBJECT -> name
            else -> null
        }
    }

    private fun construct(owner: IrClass): String? {
        val name: String = owner.kotlinFqName.asString()
        if (owner.kind == ClassKind.OBJECT) return name
        val constructor = owner.primaryConstructor
        val arguments: List<String?> =
            constructor
                ?.declared
                .orEmpty()
                .filter { it.defaultValue == null }
                .map { parameter ->
                    val parameterName: String = parameter.name.asString()
                    of(parameter.type, parameterName)?.let { "$parameterName = $it" }
                }
        return if (constructor == null || null in arguments) null
        else "$name(${arguments.joinToString()})"
    }
}
