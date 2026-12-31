package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.types.classFqName
import org.jetbrains.kotlin.ir.types.getClass
import org.jetbrains.kotlin.ir.util.hasAnnotation
import org.jetbrains.kotlin.ir.util.kotlinFqName
import org.jetbrains.kotlin.name.render

/**
 * The tokens of the themes of [file], as JSON: what a public object gives with `@Composable`
 * properties, as `SampleTheme.color.primary`, each property of the object being a group.
 */
@OptIn(UnsafeDuringIrConstructionAPI::class)
internal fun storyTokens(file: IrFile): List<String> =
    file.declarations
        .filterIsInstance<IrClass>()
        .filter { it.kind == ClassKind.OBJECT && it.visibility == DescriptorVisibilities.PUBLIC }
        .flatMap { theme ->
            theme.declarations.filterIsInstance<IrProperty>().mapNotNull { property ->
                val getter = property.getter
                val type: IrClass? =
                    getter?.takeIf { it.hasAnnotation(StoryIds.composable) }?.returnType?.getClass()
                val name: String = property.name.asString()
                val read = "${theme.kotlinName}.${property.name.render()}"
                val tokens: List<String> = type?.let { tokens(it, "", read, DEPTH) }.orEmpty()
                if (tokens.isEmpty()) null
                else jsonObject("name" to name.json(), "tokens" to jsonArray(tokens))
            }
        }

@OptIn(UnsafeDuringIrConstructionAPI::class)
private fun tokens(owner: IrClass, prefix: String, read: String, depth: Int): List<String> =
    owner.declarations
        .filterIsInstance<IrProperty>()
        .filter { it.visibility == DescriptorVisibilities.PUBLIC }
        .flatMap { property ->
            val type = property.getter?.returnType
            val name: String = property.name.asString()
            val path = "$prefix$name"
            val call = "$read.${property.name.render()}"
            val nested: IrClass? = type?.getClass()
            when {
                type?.classFqName?.asString() in VALUES ->
                    listOf(jsonObject("name" to path.json(), "read" to call.json()))
                // Only the classes of the theme, not the ones of libraries
                depth > 0 && nested?.packageName == owner.packageName ->
                    tokens(nested, "$path.", call, depth - 1)
                else -> emptyList()
            }
        }

private val IrClass.packageName: String
    get() = kotlinFqName.parent().asString()

private const val DEPTH = 3

private val VALUES: Set<String> =
    setOf(
        "androidx.compose.ui.graphics.Color",
        "androidx.compose.ui.unit.Dp",
        "androidx.compose.ui.text.TextStyle",
    )
