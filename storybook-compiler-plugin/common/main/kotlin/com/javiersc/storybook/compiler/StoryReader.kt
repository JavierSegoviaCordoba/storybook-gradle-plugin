package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.expressions.IrConstructorCall
import org.jetbrains.kotlin.ir.util.getAnnotation
import org.jetbrains.kotlin.ir.util.kotlinFqName
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.render

/** Tells something wrong in the code of the project, with what to do. */
// TODO: report diagnostics of the compiler, from FIR, so the IDE underlines the error where it is
internal typealias Report = (String) -> Unit

/** The story of a function, as JSON, or null when something of it can't be shown. */
internal class StoryReader(private val parameters: StoryParameters, private val report: Report) {

    fun read(function: IrSimpleFunction): String? {
        val screen: IrConstructorCall? = function.getAnnotation(StoryIds.screen)
        val annotation: IrConstructorCall =
            function.getAnnotation(StoryIds.component) ?: screen ?: return null
        val read: List<String>? = parameters.read(function, function.declared)
        if (!canBeDrawn(function, report) || read == null) return null
        fun argument(key: String): String = annotation.string(Name.identifier(key)).orEmpty().json()
        val written: WrittenFunction = function.written
        return jsonObject(
            *identity(function),
            "group" to argument("group"),
            "name" to argument("name"),
            "address" to argument("id"),
            "parameters" to jsonArray(read),
            "screen" to "${screen != null}",
            "code" to written.code.json(),
            "kdoc" to written.kdoc.json(),
        )
    }

    /** The theme: its last parameter is the content, the others are chosen in the top bar. */
    fun readTheme(function: IrSimpleFunction): String? {
        val content = function.declared.lastOrNull()?.takeIf { it.type.isComposableType }
        if (content == null) {
            report("The theme '${function.name}' needs a last parameter for the content.")
        }
        val read: List<String>? = parameters.read(function, function.declared.dropLast(1))
        if (!canBeDrawn(function, report) || read == null || content == null) return null
        return jsonObject(
            *identity(function),
            "content" to content.name.render().json(),
            "parameters" to jsonArray(read),
        )
    }

    private fun identity(function: IrSimpleFunction): Array<Pair<String, String>> =
        arrayOf(
            "package" to function.kotlinFqName.parent().asString().json(),
            "function" to function.name.asString().json(),
            "kotlin" to function.kotlinFqName.render().json(),
            "public" to "${function.visibility == DescriptorVisibilities.PUBLIC}",
        )
}
