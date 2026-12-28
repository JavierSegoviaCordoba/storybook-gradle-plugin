package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirValueParameter
import org.jetbrains.kotlin.fir.declarations.collectEnumEntries
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import org.jetbrains.kotlin.fir.declarations.getStringArgument
import org.jetbrains.kotlin.fir.declarations.utils.isEnumClass
import org.jetbrains.kotlin.fir.expressions.FirLiteralExpression
import org.jetbrains.kotlin.fir.expressions.FirPropertyAccessExpression
import org.jetbrains.kotlin.fir.references.FirNamedReference
import org.jetbrains.kotlin.fir.resolve.toRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.isMarkedNullable
import org.jetbrains.kotlin.name.Name

/** How a type is chosen in Storybook, and the value it has without any other. */
internal data class StoryControl(
    val type: String,
    val fallback: String,
    val options: List<String> = emptyList(),
    val enumClass: String = "",
) {
    /** The value of `@StoryValue`, or else the default of Kotlin, or else [fallback]. */
    fun valueOf(parameter: FirValueParameter, session: FirSession, report: Report): String? {
        val written: String? =
            parameter
                .getAnnotationByClassId(StoryIds.value, session)
                ?.getStringArgument(Name.identifier("value"))
        val default = parameter.defaultValue
        val kotlin: String? =
            when (default) {
                is FirLiteralExpression -> default.value?.toString()
                is FirPropertyAccessExpression ->
                    (default.calleeReference as? FirNamedReference)?.name?.asString()
                else -> null
            }?.takeIf(::accepts)
        val value: String? = written ?: kotlin
        return when {
            value != null && accepts(value) -> value
            value != null -> fail(parameter, report, "'$value' is not a value of its type")
            default != null && type != "action" ->
                fail(parameter, report, "its default can't be read, write it in @StoryValue")
            else -> fallback
        }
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

internal class StoryControls(private val session: FirSession) {

    fun control(type: ConeKotlinType, name: String): StoryControl? {
        if (type.isMarkedNullable) return null
        return when (type.classId?.asSingleFqName()?.asString()) {
            "kotlin.String" -> StoryControl("string", name)
            "kotlin.Boolean" -> StoryControl("boolean", "false")
            "kotlin.Int" -> StoryControl("int", "0")
            "kotlin.Float" -> StoryControl("float", "0")
            "kotlin.Double" -> StoryControl("double", "0")
            "kotlin.Function0" -> StoryControl("action", "")
            else -> enum(type)
        }
    }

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
