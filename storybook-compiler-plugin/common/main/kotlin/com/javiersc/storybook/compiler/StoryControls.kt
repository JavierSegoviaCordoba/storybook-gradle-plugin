package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirValueParameter
import org.jetbrains.kotlin.fir.declarations.collectEnumEntries
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import org.jetbrains.kotlin.fir.declarations.getStringArgument
import org.jetbrains.kotlin.fir.declarations.utils.isEnumClass
import org.jetbrains.kotlin.fir.declarations.utils.isSealed
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.expressions.FirLiteralExpression
import org.jetbrains.kotlin.fir.expressions.FirPropertyAccessExpression
import org.jetbrains.kotlin.fir.references.FirNamedReference
import org.jetbrains.kotlin.fir.resolve.toRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.isMarkedNullable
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
) {
    /** Whether a parameter with a default has a control: only when its value is known. */
    fun isShown(parameter: FirValueParameter, session: FirSession): Boolean =
        when {
            fillsNull && isNull(parameter.defaultValue) -> true
            type == "sample" -> false
            else ->
                type == "action" ||
                    written(parameter, session) != null ||
                    kotlinDefault(parameter) != null
        }

    /** The value of `@StoryValue`, or else the default of Kotlin, or else [fallback]. */
    fun valueOf(parameter: FirValueParameter, session: FirSession, report: Report): String? {
        val written: String? = written(parameter, session)
        val kotlin: String? = kotlinDefault(parameter)
        val value: String? = written ?: kotlin
        return when {
            value != null && accepts(value) -> value
            value != null -> fail(parameter, report, "'$value' is not a value of its type")
            else -> fallback
        }
    }

    private fun isNull(default: FirExpression?): Boolean =
        default is FirLiteralExpression && default.value == null

    private fun written(parameter: FirValueParameter, session: FirSession): String? =
        parameter
            .getAnnotationByClassId(StoryIds.value, session)
            ?.getStringArgument(Name.identifier("value"))

    private fun kotlinDefault(parameter: FirValueParameter): String? {
        val default = parameter.defaultValue
        val value: String? =
            when (default) {
                is FirLiteralExpression -> default.value?.toString()
                is FirPropertyAccessExpression ->
                    (default.calleeReference as? FirNamedReference)?.name?.asString()
                else -> null
            }
        return value?.takeIf(::accepts)
    }

    private fun fail(parameter: FirValueParameter, report: Report, reason: String): String? {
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

internal class StoryControls(private val session: FirSession) {

    private val samples = StorySamples(session)

    fun control(type: ConeKotlinType, name: String): StoryControl? {
        val id: String = type.fqName
        // A callback may be absent, any other absent value has no control
        return when {
            id.startsWith("kotlin.Function") && samples.returnsUnit(type) ->
                StoryControl("action", "", arguments = samples.arguments(type))
            samples.isFunction(type) -> sample(type, name, fillsNull = true)
            type.isMarkedNullable -> nullable(type, id, name)
            id == "kotlin.String" -> StoryControl("string", name)
            id == "kotlin.Boolean" -> StoryControl("boolean", "false")
            id == "kotlin.Int" -> StoryControl("int", "0")
            id == "kotlin.Float" -> StoryControl("float", "0")
            id == "kotlin.Double" -> StoryControl("double", "0")
            else -> choice(type) ?: sample(type, name)
        }
    }

    /** Texts, pictures and lists of options are filled; the rest has no control when absent. */
    private fun nullable(type: ConeKotlinType, id: String, name: String): StoryControl? =
        when (id) {
            // Empty in Storybook is null in the component
            "kotlin.String" -> StoryControl("string?", name, fillsNull = true, nullable = true)
            in PICTURES -> sample(type, name, fillsNull = true)
            else -> choice(type)?.copy(fillsNull = true)
        }

    /** A composable lambda that draws something. */
    private fun isSlot(type: ConeKotlinType): Boolean =
        samples.isFunction(type) && samples.returnsUnit(type) && type.fqName.startsWith(COMPOSABLE)

    private fun sample(
        type: ConeKotlinType,
        name: String,
        fillsNull: Boolean = false,
    ): StoryControl? {
        val sample: String? =
            if (type.fqName in PICTURES) samples.picture(type) else samples.of(type, name)
        return sample?.let {
            StoryControl(
                "sample",
                "",
                samples = listOf(it),
                fillsNull = fillsNull,
                slot = isSlot(type),
                nullable = type.isMarkedNullable,
            )
        }
    }

    /** A dropdown, of the entries of an enum or of the cases of a sealed type. */
    private fun choice(type: ConeKotlinType): StoryControl? {
        val symbol = type.toRegularClassSymbol(session) ?: return null
        val name: String = symbol.classId.asSingleFqName().asString()
        val cases: Map<String, String> =
            when {
                symbol.isEnumClass ->
                    symbol.fir.collectEnumEntries(session).associate {
                        it.name.asString() to "$name.${it.name}"
                    }
                symbol.isSealed -> samples.sealed(symbol)
                else -> emptyMap()
            }
        val kind: String = if (symbol.isEnumClass) "enum" else "sealed"
        return cases.keys.firstOrNull()?.let { first ->
            StoryControl(
                kind,
                first,
                cases.keys.toList(),
                enumClass = name,
                samples = cases.values.toList(),
            )
        }
    }
}

private val PICTURES: Set<String> =
    setOf(
        "androidx.compose.ui.graphics.vector.ImageVector",
        "androidx.compose.ui.graphics.painter.Painter",
    )
