package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.expressions.IrConst
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrGetEnumValue
import org.jetbrains.kotlin.ir.expressions.IrGetObjectValue
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.getClass
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.util.getAnnotation
import org.jetbrains.kotlin.ir.util.kotlinFqName
import org.jetbrains.kotlin.name.Name

/** How a type is chosen in Storybook, and the value it has without any other. */
internal data class StoryControl(
    val type: String,
    val fallback: String,
    val options: List<String> = emptyList(),
    val enumClass: String = "",
    /** How many values a callback receives. */
    val arguments: Int = 0,
    /** The Kotlin of each option of a sealed type, or of what has no control. */
    val samples: List<String> = emptyList(),
    /** Whether it is shown with something in it although its default of Kotlin is `null`. */
    val fillsNull: Boolean = false,
    /** Whether it receives content, so any component can be chosen for it. */
    val slot: Boolean = false,
    /** Whether `null` can be chosen. */
    val nullable: Boolean = false,
    /** The cases of a sealed type, as JSON. */
    val cases: List<String> = emptyList(),
) {
    /** Whether a parameter with a default has a control: only when its value is known. */
    fun isShown(parameter: IrValueParameter): Boolean =
        when {
            fillsNull && isNull(parameter.defaultValue?.expression) -> true
            type == "sample" -> false
            else ->
                type == "action" || written(parameter) != null || kotlinDefault(parameter) != null
        }

    /** The value of `@StoryValue`, or else the default of Kotlin, or else [fallback]. */
    fun valueOf(parameter: IrValueParameter, report: Report): String? {
        val written: String? = written(parameter)
        val kotlin: String? = kotlinDefault(parameter)
        val value: String? = written ?: kotlin
        return when {
            value != null && accepts(value) -> value
            value != null -> fail(parameter, report, "'$value' is not a value of its type")
            else -> fallback
        }
    }

    private fun isNull(default: IrExpression?): Boolean =
        default is IrConst && default.value == null

    private fun written(parameter: IrValueParameter): String? =
        parameter.getAnnotation(StoryIds.value)?.string(Name.identifier("value"))

    @OptIn(UnsafeDuringIrConstructionAPI::class)
    private fun kotlinDefault(parameter: IrValueParameter): String? {
        val value: String? =
            when (val default: IrExpression? = parameter.defaultValue?.expression) {
                is IrConst -> default.value?.toString()
                is IrGetEnumValue -> default.symbol.owner.name.asString()
                is IrGetObjectValue -> default.symbol.owner.name.asString()
                else -> null
            }
        return value?.takeIf(::accepts)
    }

    private fun fail(parameter: IrValueParameter, report: Report, reason: String): String? {
        report("Parameter '${parameter.name.asString()}': $reason.")
        return null
    }

    private fun accepts(value: String): Boolean =
        when (type) {
            "boolean" -> value.toBooleanStrictOrNull() != null
            "int" -> value.toIntOrNull() != null
            "float",
            "double" -> value.toDoubleOrNull() != null
            "enum",
            "sealed" -> value in options
            else -> true
        }
}

internal class StoryControls {

    private val samples = StorySamples()

    fun control(type: IrType, name: String): StoryControl? {
        val id: String = type.fqName
        // A callback may be absent, any other absent value has no control
        return when {
            type.isFunctionType && !type.isComposableType && type.returnsUnit ->
                StoryControl("action", "", arguments = type.lambdaParameters)
            type.isFunctionType -> sample(type, name, fillsNull = true)
            type.isMarkedNullable() -> nullable(type, id, name)
            id == "kotlin.String" -> StoryControl("string", name)
            id == "kotlin.Boolean" -> StoryControl("boolean", "false")
            id == "kotlin.Int" -> StoryControl("int", "0")
            id == "kotlin.Float" -> StoryControl("float", "0")
            id == "kotlin.Double" -> StoryControl("double", "0")
            else -> choice(type) ?: sample(type, name)
        }
    }

    /** Texts, pictures and lists of options are filled; the rest has no control when absent. */
    private fun nullable(type: IrType, id: String, name: String): StoryControl? =
        when (id) {
            // Empty in Storybook is null in the component
            "kotlin.String" -> StoryControl("string?", name, fillsNull = true, nullable = true)
            in PICTURES -> sample(type, name, fillsNull = true)
            else -> choice(type)?.copy(fillsNull = true)
        }

    /** A composable lambda that draws something. */
    private fun isSlot(type: IrType): Boolean =
        type.isFunctionType && type.returnsUnit && type.isComposableType

    private fun sample(
        type: IrType,
        name: String,
        fillsNull: Boolean = false,
    ): StoryControl? {
        // An icon is chosen among the ones of the project
        val kind: String =
            when (type.fqName) {
                IMAGE_VECTOR -> "icon"
                PAINTER -> "image"
                else -> "sample"
            }
        val sample: String? =
            if (type.fqName in PICTURES) samples.picture(type) else samples.of(type, name)
        return sample?.let {
            StoryControl(
                kind,
                "",
                samples = listOf(it),
                fillsNull = fillsNull,
                slot = isSlot(type),
                nullable = type.isMarkedNullable(),
            )
        }
    }

    /** A dropdown, of the entries of an enum or of the cases of a sealed type. */
    @OptIn(UnsafeDuringIrConstructionAPI::class)
    private fun choice(type: IrType): StoryControl? {
        val owner = type.getClass() ?: return null
        val name: String = owner.kotlinFqName.asString()
        val enum: Boolean = owner.kind == ClassKind.ENUM_CLASS
        val cases: Map<String, String> =
            when {
                enum -> samples.entries(owner).associateWith { "$name.$it" }
                owner.modality == Modality.SEALED -> samples.sealed(owner)
                else -> emptyMap()
            }
        val kind: String = if (enum) "enum" else "sealed"
        return cases.keys.firstOrNull()?.let { first ->
            StoryControl(
                kind,
                first,
                cases.keys.toList(),
                enumClass = name,
                samples = cases.values.toList(),
                cases = if (enum) emptyList() else StoryCases(samples).json(owner),
            )
        }
    }
}

private val PICTURES: Set<String> =
    setOf(
        "androidx.compose.ui.graphics.vector.ImageVector",
        "androidx.compose.ui.graphics.painter.Painter",
    )
