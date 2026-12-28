package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirNamedFunction
import org.jetbrains.kotlin.fir.declarations.FirValueParameter
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import org.jetbrains.kotlin.fir.declarations.getStringArgument
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.name.Name

// Temporary: they should be as diagnostics of the compiler, so the IDE underlines them. The devkit
// loads
//  the plugin without relocating `com.intellij`, which a diagnostic factory needs.
internal typealias Report = (String) -> Unit

/** The story of a function, as JSON, or null when something of it can't be shown. */
internal class StoryReader(private val session: FirSession) {

    fun read(packageName: String, function: FirNamedFunction, report: Report): String? {
        val annotation = function.getAnnotationByClassId(StoryIds.component, session)
        val name: String = function.name.asString()
        val parameters: List<Parameter> =
            function.valueParameters.map { parameter -> parameter(name, parameter, report) }
        val written: List<String> = parameters.filterIsInstance<Parameter.Written>().map { it.json }
        fun argument(key: String): String =
            annotation?.getStringArgument(Name.identifier(key)).orEmpty()
        return if (annotation == null || Parameter.Wrong in parameters) {
            null
        } else {
            """{"package":${packageName.json()},"function":${name.json()},""" +
                """"group":${argument("group").json()},"name":${argument("name").json()},""" +
                """"parameters":[${written.joinToString(",")}],""" +
                """"start":${function.source?.startOffset},"end":${function.source?.endOffset}}"""
        }
    }

    /** The theme: its last parameter is the content, the others are chosen in the top bar. */
    fun readTheme(packageName: String, function: FirNamedFunction, report: Report): String? {
        val name: String = function.name.asString()
        val parameters: List<Parameter> =
            function.valueParameters.dropLast(1).map { parameter(name, it, report) }
        val written: List<String> = parameters.filterIsInstance<Parameter.Written>().map { it.json }
        val content: String? = function.valueParameters.lastOrNull()?.name?.asString()
        if (content == null) {
            report("The theme '$name' needs a last parameter for the content.")
        }
        return if (content == null || Parameter.Wrong in parameters) {
            null
        } else {
            """{"package":${packageName.json()},"function":${name.json()},""" +
                """"content":${content.json()},"parameters":[${written.joinToString(",")}]}"""
        }
    }

    private fun parameter(
        function: String,
        parameter: FirValueParameter,
        report: Report,
    ): Parameter {
        val name: String = parameter.name.asString()
        val control: StoryControl? =
            StoryControls(session).control(parameter.returnTypeRef.coneType, name)
        // What can't be chosen in Storybook keeps its default of Kotlin
        val leftOut: Boolean =
            parameter.defaultValue != null && control?.isShown(parameter, session) != true
        val value: String? = if (leftOut) null else control?.valueOf(parameter, session, report)
        if (control == null && !leftOut) {
            val type = parameter.returnTypeRef.coneType.classId?.asSingleFqName()?.asString()
            report(
                "Storybook can't show the parameter '$name' of '$function' yet: its type is " +
                    "${type ?: "unknown"}. Give it a default value."
            )
        }
        return when {
            leftOut -> Parameter.LeftOut
            control == null || value == null -> Parameter.Wrong
            else ->
                Parameter.Written(
                    """{"name":${name.json()},"type":${control.type.json()},""" +
                        """"value":${value.json()},"enum":${control.enumClass.json()},""" +
                        """"arguments":${control.arguments},""" +
                        """"nullable":${control.nullable},""" +
                        """"slot":${control.slot},""" +
                        """"options":[${control.options.joinToString(",") { it.json() }}],""" +
                        """"samples":[${control.samples.joinToString(",") { it.json() }}]}"""
                )
        }
    }

    private sealed interface Parameter {
        data class Written(val json: String) : Parameter

        data object LeftOut : Parameter

        data object Wrong : Parameter
    }
}
