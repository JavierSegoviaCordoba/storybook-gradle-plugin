package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.expressions.IrConst
import org.jetbrains.kotlin.ir.expressions.IrGetEnumValue
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.types.getClass
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.name.render

/**
 * The cases of the sealed types of [file], by the type. Only the file that declares a type knows
 * the defaults of its cases: the others see a compiled class, without them.
 */
@OptIn(UnsafeDuringIrConstructionAPI::class)
internal fun storySealed(file: IrFile): Map<String, String> {
    fun sealed(declaration: IrDeclaration): List<IrClass> =
        if (declaration !is IrClass) emptyList()
        else
            declaration.declarations.flatMap(::sealed) +
                listOfNotNull(declaration.takeIf { it.modality == Modality.SEALED })
    val cases = StoryCases(StorySamples())
    return file.declarations
        .flatMap(::sealed)
        .associate { it.kotlinName to jsonArray(cases.json(it)) }
        .filterValues { it != "[]" }
}

/**
 * The cases of a sealed type with what of each one can be edited, as JSON: the arguments of its
 * constructor that are a text, a boolean, a number, an enum, an icon or an image.
 */
@OptIn(UnsafeDuringIrConstructionAPI::class)
internal class StoryCases(private val samples: StorySamples) {

    fun json(owner: IrClass): List<String> =
        sealedCases(owner).mapNotNull { case ->
            samples.construct(case.owner)?.let { case(case, it) }
        }

    private fun case(case: SealedCase, sample: String): String {
        val owner: IrClass = case.owner
        val constructor = owner.primaryConstructor.takeIf { owner.kind != ClassKind.OBJECT }
        val fields: MutableList<String> = mutableListOf()
        val fixed: MutableList<String> = mutableListOf()
        for (parameter in constructor?.declared.orEmpty()) {
            val field: String? = field(parameter)
            if (field != null) {
                fields += field
            } else if (parameter.defaultValue == null) {
                val value: String? = samples.of(parameter.type, parameter.name.asString())
                value?.let { fixed += "${parameter.name.render()} = $it" }
            }
        }
        return jsonObject(
            "name" to case.name.json(),
            "kotlin" to owner.kotlinName.json(),
            "written" to owner.shortName.json(),
            "sample" to sample.json(),
            "public" to "${owner.isSeenByAll}",
            "fixed" to jsonArray(fixed.map { it.json() }),
            "fields" to jsonArray(fields),
        )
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
        // Any other type is told as an enum without being one
        val isKnown: Boolean = enum != null || type != "enum"
        if (!isKnown || value == null) return null
        return jsonObject(
            "name" to name.json(),
            "kotlin" to parameter.name.render().json(),
            "type" to type.json(),
            "value" to value.json(),
            "enum" to enum?.kotlinName.orEmpty().json(),
            "options" to jsonArray(options.map { it.json() }),
            "written" to jsonArray(enum?.let(samples::writtenEntries).orEmpty().map { it.json() }),
        )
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
