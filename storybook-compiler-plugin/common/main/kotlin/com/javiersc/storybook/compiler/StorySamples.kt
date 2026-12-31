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
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.name.render

private const val LIST_SIZE = 3

/** The Kotlin of a value of each type, for what has no control. */
@OptIn(UnsafeDuringIrConstructionAPI::class)
internal class StorySamples {

    /** What is being written, as a case may have its own type inside. */
    private val building: MutableSet<IrClass> = mutableSetOf()

    fun of(type: IrType, name: String): String? =
        when {
            type.isFunctionType && type.returnsUnit ->
                type.lambda(if (type.isComposableType) "Slot(${name.kotlinLiteral()})" else "")
            type.isFunctionType -> type.returned?.let { of(it, name) }?.let { type.lambda(it) }
            type.isMarkedNullable() -> "null"
            else -> plain(type, name)
        }

    /** The sample of a picture, also when it may be absent. */
    fun picture(type: IrType): String? = plain(type, "")

    fun entries(owner: IrClass): List<String> =
        owner.declarations.filterIsInstance<IrEnumEntry>().map { it.name.asString() }

    /** The [entries] as the code that imports the enum reads. */
    fun writtenEntries(owner: IrClass): List<String> =
        owner.declarations.filterIsInstance<IrEnumEntry>().map {
            "${owner.shortName}.${it.name.render()}"
        }

    private fun plain(type: IrType, name: String): String? =
        when (type.fqName) {
            "kotlin.String" -> name.kotlinLiteral()
            "kotlin.Boolean" -> "false"
            "kotlin.Int" -> "0"
            "kotlin.Float" -> "0f"
            "kotlin.Double" -> "0.0"
            IMAGE_VECTOR -> "sampleIcon"
            PAINTER -> "samplePicture"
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
                if (generic) "$name ${index + 1}".kotlinLiteral() else of(element, name)
            }
        return if (null in items) null else "listOf(${items.joinToString()})"
    }

    private fun of(owner: IrClass): String? =
        when {
            owner.kind == ClassKind.ENUM_CLASS -> firstEntry(owner)
            // One that every module can write, if there is any
            owner.modality == Modality.SEALED ->
                sealedCases(owner)
                    .sortedByDescending { it.owner.isSeenByAll }
                    .firstNotNullOfOrNull { construct(it.owner) }
            owner.kind == ClassKind.OBJECT -> owner.kotlinName
            else -> null
        }

    private fun firstEntry(owner: IrClass): String? {
        val entry = owner.declarations.filterIsInstance<IrEnumEntry>().firstOrNull()
        return entry?.let { "${owner.kotlinName}.${it.name.render()}" }
    }

    /** The Kotlin of [case], or null when something that it needs has no sample. */
    fun construct(case: IrClass): String? {
        if (case.kind == ClassKind.OBJECT) return case.kotlinName
        val constructor = case.primaryConstructor ?: return null
        if (!building.add(case)) return null
        val arguments: List<String?> =
            constructor.declared
                .filter { it.defaultValue == null }
                .map { parameter ->
                    of(parameter.type, parameter.name.asString())?.let {
                        "${parameter.name.render()} = $it"
                    }
                }
        building -= case
        return if (null in arguments) null else "${case.kotlinName}(${arguments.joinToString()})"
    }
}
