package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.types.classFqName
import org.jetbrains.kotlin.ir.util.getAnnotation
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.render

/** Reads how each parameter of a story is chosen in Storybook. */
internal class StoryParameters(finder: DeclarationFinder, private val report: Report) {

    private val providers = StoryProviders(finder, report)

    /** The [chosen] parameters of [function] that have a control, or null if one can't be shown. */
    fun read(function: IrSimpleFunction, chosen: List<IrValueParameter>): List<String>? {
        val read: List<Parameter> = chosen.map { parameter(function, it) }
        return if (Parameter.Wrong in read) null
        else read.filterIsInstance<Parameter.Written>().map { it.json }
    }

    private fun parameter(function: IrSimpleFunction, parameter: IrValueParameter): Parameter {
        val name: String = parameter.name.asString()
        val from: String =
            parameter.getAnnotation(StoryIds.value)?.string(Name.identifier("from")).orEmpty()
        if (from.isNotEmpty()) {
            val sample: String =
                providers.sample(function, parameter, from) ?: return Parameter.Wrong
            return written(parameter, StoryControl("sample", "", sample = sample), "", "")
        }
        val control: StoryControl? = StoryControls().control(parameter.type, name)
        // What can't be chosen in Storybook keeps its default of Kotlin
        val isLeftOut: Boolean =
            parameter.defaultValue != null && control?.isShown(parameter) != true
        val value: String? = if (isLeftOut) null else control?.valueOf(parameter, report)
        if (control == null && !isLeftOut) {
            val type = parameter.type.classFqName?.asString()
            report(
                "Storybook can't show the parameter '$name' of '${function.name}' yet: its type " +
                    "is ${type ?: "unknown"}. Give it a default value."
            )
        }
        return when {
            isLeftOut -> Parameter.LeftOut
            control == null || value == null -> Parameter.Wrong
            else -> written(parameter, control, value, changedBy(function, parameter))
        }
    }

    private fun written(
        parameter: IrValueParameter,
        control: StoryControl,
        value: String,
        changes: String,
    ): Parameter.Written =
        Parameter.Written(
            jsonObject(
                "name" to parameter.name.asString().json(),
                "kotlin" to parameter.name.render().json(),
                "type" to control.type.json(),
                "value" to value.json(),
                "enum" to control.enumClass.json(),
                "arguments" to "${control.arguments}",
                "changes" to changes.json(),
                "nullable" to "${control.nullable}",
                "slot" to "${control.slot}",
                "options" to jsonArray(control.options.map { it.json() }),
                "written" to jsonArray(control.written.map { it.json() }),
                "cases" to jsonArray(control.cases),
                "sample" to control.sample.json(),
            )
        )

    private sealed interface Parameter {
        data class Written(val json: String) : Parameter

        data object LeftOut : Parameter

        data object Wrong : Parameter
    }
}
