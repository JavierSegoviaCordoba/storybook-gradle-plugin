package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirValueParameter
import org.jetbrains.kotlin.fir.declarations.collectEnumEntries
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import org.jetbrains.kotlin.fir.declarations.getStringArgument
import org.jetbrains.kotlin.fir.declarations.utils.isEnumClass
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.expressions.FirLiteralExpression
import org.jetbrains.kotlin.fir.expressions.FirPropertyAccessExpression
import org.jetbrains.kotlin.fir.references.FirNamedReference
import org.jetbrains.kotlin.fir.resolve.toRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.isMarkedNullable
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.Name

/** How a type is chosen in Storybook, and the value it has without any other. */
internal data class StoryControl(
    val type: String,
    val fallback: String,
    val options: List<String> = emptyList(),
    val enumClass: String = "",
    /** How many values a callback receives. */
    val arguments: Int = 0,
) {
    /** Whether a parameter with a default has a control: only when its value is known. */
    fun isShown(parameter: FirValueParameter, session: FirSession): Boolean =
        type !in listOf("slot", "icon") &&
            (type == "action" ||
                written(parameter, session) != null ||
                (type == "string?" && isNull(parameter.defaultValue)) ||
                kotlinDefault(parameter) != null)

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
            "enum" -> value in options
            else -> true
        }
}

private const val COMPOSABLE = "androidx.compose.runtime.internal.ComposableFunction"

internal class StoryControls(private val session: FirSession) {

    fun control(type: ConeKotlinType, name: String): StoryControl? {
        val id: String = type.classId?.asSingleFqName()?.asString().orEmpty()
        // A callback may be absent, any other absent value has no control
        val callback: Boolean = id.startsWith("kotlin.Function") && returnsUnit(type)
        return when {
            callback -> StoryControl("action", "", arguments = type.typeArguments.size - 1)
            // Empty in Storybook is null in the component
            type.isMarkedNullable ->
                if (id == "kotlin.String") StoryControl("string?", "") else null
            id == "kotlin.String" -> StoryControl("string", name)
            id == "kotlin.Boolean" -> StoryControl("boolean", "false")
            id == "kotlin.Int" -> StoryControl("int", "0")
            id == "kotlin.Float" -> StoryControl("float", "0")
            id == "kotlin.Double" -> StoryControl("double", "0")
            id == "$COMPOSABLE" + "0" && returnsUnit(type) -> StoryControl("slot", name)
            id == "androidx.compose.ui.graphics.vector.ImageVector" -> StoryControl("icon", name)
            else -> enum(type)
        }
    }

    private fun returnsUnit(type: ConeKotlinType): Boolean =
        type.typeArguments.lastOrNull()?.type?.classId?.asSingleFqName()?.asString() ==
            "kotlin.Unit"

    private fun enum(type: ConeKotlinType): StoryControl? {
        val symbol = type.toRegularClassSymbol(session)?.takeIf { it.isEnumClass }
        return symbol?.let {
            val entries: List<String> =
                it.fir.collectEnumEntries(session).map { entry -> entry.name.asString() }
            val name: String = it.classId.asSingleFqName().asString()
            StoryControl("enum", entries.first(), entries, name)
        }
    }
}
