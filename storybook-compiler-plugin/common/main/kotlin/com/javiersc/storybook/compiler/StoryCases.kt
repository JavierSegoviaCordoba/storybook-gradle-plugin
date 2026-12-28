package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.expressions.IrConst
import org.jetbrains.kotlin.ir.expressions.IrGetEnumValue
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.types.getClass
import org.jetbrains.kotlin.ir.util.kotlinFqName
import org.jetbrains.kotlin.ir.util.primaryConstructor

/**
 * The cases of a sealed type with what of each one can be edited, as JSON: the arguments of its
 * constructor that are a text, a boolean, a number or an enum.
 */
@OptIn(UnsafeDuringIrConstructionAPI::class)
internal class StoryCases(private val samples: StorySamples) {

    fun json(owner: IrClass): List<String> =
        owner.sealedSubclasses.map { symbol -> case(symbol.owner) }

    private fun case(owner: IrClass): String {
        val constructor = owner.primaryConstructor.takeIf { owner.kind != ClassKind.OBJECT }
        val fields: MutableList<String> = mutableListOf()
        val fixed: MutableList<String> = mutableListOf()
        for (parameter in constructor?.declared.orEmpty()) {
            val field: String? = field(parameter)
            val name: String = parameter.name.asString()
            if (field != null) {
                fields += field
            } else if (parameter.defaultValue == null) {
                samples.of(parameter.type, name)?.let { fixed += "$name = $it" }
            }
        }
        return """{"name":${owner.name.asString().json()},""" +
            """"call":${owner.kotlinFqName.asString().json()},""" +
            """"fixed":[${fixed.joinToString(",") { it.json() }}],""" +
            """"fields":[${fields.joinToString(",")}]}"""
    }

    /** The control of [parameter], or null when it is not edited. */
    private fun field(parameter: IrValueParameter): String? {
        val name: String = parameter.name.asString()
        val enum: IrClass? = parameter.type.getClass()?.takeIf { it.kind == ClassKind.ENUM_CLASS }
        val options: List<String> = enum?.let(samples::entries).orEmpty()
        val (type: String, sample: String) = typed(parameter.type.fqName, name, options)
        val value: String? =
            when (val default = parameter.defaultValue?.expression) {
                null -> sample
                is IrConst -> default.value?.toString()
                is IrGetEnumValue -> default.symbol.owner.name.asString()
                // What it does by itself is not replaced
                else -> null
            }
        // A nullable type has a `?` in its name, and is none of these
        val known: Boolean = enum != null || type != "enum"
        return if (!known || value == null) null
        else
            """{"name":${name.json()},"type":${type.json()},"value":${value.json()},""" +
                """"enum":${enum?.kotlinFqName?.asString().orEmpty().json()},""" +
                """"options":[${options.joinToString(",") { it.json() }}]}"""
    }

    /** The control of the type [id], with what it has without a default. */
    private fun typed(id: String, name: String, options: List<String>): Pair<String, String> =
        when (id) {
            "kotlin.String" -> "string" to name
            "kotlin.Boolean" -> "boolean" to "false"
            "kotlin.Int" -> "int" to "0"
            "kotlin.Float" -> "float" to "0"
            "kotlin.Double" -> "double" to "0"
            IMAGE_VECTOR -> "icon" to ""
            PAINTER -> "image" to ""
            else -> "enum" to options.firstOrNull().orEmpty()
        }
}
