package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.fir.backend.FirMetadataSource
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classFqName
import org.jetbrains.kotlin.ir.types.isUnit
import org.jetbrains.kotlin.ir.util.getAnnotation
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

// Temporary: they should be as diagnostics of the compiler, so the IDE underlines them. The devkit
// loads
//  the plugin without relocating `com.intellij`, which a diagnostic factory needs.
internal typealias Report = (String) -> Unit

/** The story of a function, as JSON, or null when something of it can't be shown. */
internal class StoryReader(
    /** The top level functions without parameters, that `@StoryValue(from)` can name. */
    private val providers: Map<FqName, IrSimpleFunction>
) {

    fun read(packageName: String, function: IrSimpleFunction, report: Report): String? {
        val screen = function.getAnnotation(StoryIds.screen)
        val annotation = function.getAnnotation(StoryIds.component) ?: screen
        val name: String = function.name.asString()
        val parameters: List<Parameter> =
            function.declared.map { parameter ->
                parameter(packageName, name, parameter, report)
            }
        val written: List<String> = parameters.filterIsInstance<Parameter.Written>().map { it.json }
        fun argument(key: String): String = annotation?.string(Name.identifier(key)).orEmpty()
        return if (annotation == null || Parameter.Wrong in parameters) {
            null
        } else {
            """{"package":${packageName.json()},"function":${name.json()},""" +
                """"group":${argument("group").json()},"name":${argument("name").json()},""" +
                """"address":${argument("id").json()},""" +
                """"public":${function.visibility == DescriptorVisibilities.PUBLIC},""" +
                """"parameters":[${written.joinToString(",")}],""" +
                """"screen":${screen != null},""" +
                """"start":${function.writtenStart},"end":${function.endOffset}}"""
        }
    }

    /** The theme: its last parameter is the content, the others are chosen in the top bar. */
    fun readTheme(packageName: String, function: IrSimpleFunction, report: Report): String? {
        val name: String = function.name.asString()
        val parameters: List<Parameter> =
            function.declared.dropLast(1).map { parameter(packageName, name, it, report) }
        val written: List<String> = parameters.filterIsInstance<Parameter.Written>().map { it.json }
        val content: String? = function.declared.lastOrNull()?.name?.asString()
        if (content == null) {
            report("The theme '$name' needs a last parameter for the content.")
        }
        return if (content == null || Parameter.Wrong in parameters) {
            null
        } else {
            """{"package":${packageName.json()},"function":${name.json()},""" +
                """"content":${content.json()},"parameters":[${written.joinToString(",")}],""" +
                """"public":${function.visibility == DescriptorVisibilities.PUBLIC}}"""
        }
    }

    private fun parameter(
        packageName: String,
        function: String,
        parameter: IrValueParameter,
        report: Report,
    ): Parameter {
        val name: String = parameter.name.asString()
        val from: String =
            parameter.getAnnotation(StoryIds.value)?.string(Name.identifier("from")).orEmpty()
        if (from.isNotEmpty()) return provided(packageName, parameter, from, report)
        val control: StoryControl? = StoryControls().control(parameter.type, name)
        // What can't be chosen in Storybook keeps its default of Kotlin
        val leftOut: Boolean = parameter.defaultValue != null && control?.isShown(parameter) != true
        val value: String? = if (leftOut) null else control?.valueOf(parameter, report)
        if (control == null && !leftOut) {
            val type = parameter.type.classFqName?.asString()
            report(
                "Storybook can't show the parameter '$name' of '$function' yet: its type is " +
                    "${type ?: "unknown"}. Give it a default value."
            )
        }
        return when {
            leftOut -> Parameter.LeftOut
            control == null || value == null -> Parameter.Wrong
            else -> written(name, control, value)
        }
    }

    /** What the function [from] gives, which is not chosen in Storybook. */
    private fun provided(
        packageName: String,
        parameter: IrValueParameter,
        from: String,
        report: Report,
    ): Parameter {
        val name: String = parameter.name.asString()
        val fqName: String = if (packageName.isEmpty()) from else "$packageName.$from"
        val provider: IrSimpleFunction? = providers[FqName(fqName)]
        if (provider == null || provider.visibility == DescriptorVisibilities.PRIVATE) {
            report(
                "Parameter '$name': there is no function '$from' without parameters, not private, " +
                    "in its package."
            )
            return Parameter.Wrong
        }
        val type: IrType = parameter.type
        val draws: Boolean = type.isFunctionType && provider.returnType.isUnit()
        val ignored: String =
            if (draws && type.lambdaParameters > 1) {
                List(type.lambdaParameters) { "_" }.joinToString() + " -> "
            } else ""
        val sample: String = if (draws) "{ $ignored$fqName() }" else "$fqName()"
        return written(name, StoryControl("sample", "", samples = listOf(sample)), "")
    }

    private fun written(name: String, control: StoryControl, value: String): Parameter.Written =
        Parameter.Written(
            """{"name":${name.json()},"type":${control.type.json()},""" +
                """"value":${value.json()},"enum":${control.enumClass.json()},""" +
                """"arguments":${control.arguments},""" +
                """"nullable":${control.nullable},""" +
                """"slot":${control.slot},""" +
                """"options":[${control.options.joinToString(",") { it.json() }}],""" +
                """"cases":[${control.cases.joinToString(",")}],""" +
                """"samples":[${control.samples.joinToString(",") { it.json() }}]}"""
        )

    private sealed interface Parameter {
        data class Written(val json: String) : Parameter

        data object LeftOut : Parameter

        data object Wrong : Parameter
    }
}

/** Where it is written from, with its KDoc and annotations: the offset of IR leaves them out. */
private val IrSimpleFunction.writtenStart: Int
    get() = (metadata as? FirMetadataSource.Function)?.fir?.source?.startOffset ?: startOffset
