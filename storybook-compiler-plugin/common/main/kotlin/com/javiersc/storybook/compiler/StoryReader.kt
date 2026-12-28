package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirNamedFunction
import org.jetbrains.kotlin.fir.declarations.FirValueParameter
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import org.jetbrains.kotlin.fir.declarations.getStringArgument
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.name.Name

// TODO: report them as diagnostics of the compiler, so the IDE underlines them. The devkit loads
//  the plugin without relocating `com.intellij`, which a diagnostic factory needs.
internal typealias Report = (String) -> Unit

/** The story of a function, as JSON, or null when something of it can't be shown. */
internal class StoryReader(private val session: FirSession) {

    fun read(packageName: String, function: FirNamedFunction, report: Report): String? {
        val annotation = function.getAnnotationByClassId(StoryIds.component, session) ?: return null
        val name: String = function.name.asString()
        val parameters: List<String?> =
            function.valueParameters.map { parameter -> parameter(name, parameter, report) }
        if (null in parameters) return null
        fun argument(key: String): String =
            annotation.getStringArgument(Name.identifier(key)).orEmpty()
        return """{"package":${packageName.json()},"function":${name.json()},""" +
            """"group":${argument("group").json()},"name":${argument("name").json()},""" +
            """"parameters":[${parameters.joinToString(",")}],""" +
            """"start":${function.source?.startOffset},"end":${function.source?.endOffset}}"""
    }

    private fun parameter(function: String, parameter: FirValueParameter, report: Report): String? {
        val name: String = parameter.name.asString()
        val control: StoryControl? =
            StoryControls(session).control(parameter.returnTypeRef.coneType, name)
        if (control == null) {
            val type = parameter.returnTypeRef.coneType.classId?.asSingleFqName()?.asString()
            report(
                "Storybook can't show the parameter '$name' of '$function' yet: its type is " +
                    "${type ?: "unknown"}. It shows String, Boolean, Int, Float, Double, enums " +
                    "and () -> Unit.",
            )
            return null
        }
        val value: String = control.valueOf(parameter, session, report) ?: return null
        return """{"name":${name.json()},"type":${control.type.json()},"value":${value.json()},""" +
            """"enum":${control.enumClass.json()},""" +
            """"options":[${control.options.joinToString(",") { it.json() }}]}"""
    }
}
