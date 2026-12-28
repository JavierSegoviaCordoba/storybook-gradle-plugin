package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrParameterKind
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.types.classFqName
import org.jetbrains.kotlin.ir.util.kotlinFqName

/**
 * The icons of [file], as JSON: its properties that are an `ImageVector`, at the top level or in an
 * object, that the code of the stories can read.
 */
@OptIn(UnsafeDuringIrConstructionAPI::class)
internal fun storyAssets(file: IrFile): List<String> =
    file.declarations.flatMap(::properties).filter(::isIcon).map { property ->
        val name: String = property.name.asString()
        val owner = property.parent as? IrClass
        val call: String =
            if (owner == null) "${file.packageFqName.asString()}.$name"
            else "${owner.kotlinFqName.asString()}.$name"
        """{"name":${name.json()},"call":${call.json()}}"""
    }

@OptIn(UnsafeDuringIrConstructionAPI::class)
private fun properties(declaration: IrDeclaration): List<IrProperty> =
    when {
        declaration is IrProperty -> listOf(declaration)
        declaration is IrClass &&
            declaration.kind == ClassKind.OBJECT &&
            declaration.visibility != DescriptorVisibilities.PRIVATE ->
            declaration.declarations.filterIsInstance<IrProperty>()
        else -> emptyList()
    }

private fun isIcon(property: IrProperty): Boolean {
    val getter = property.getter ?: return false
    return property.visibility != DescriptorVisibilities.PRIVATE &&
        getter.parameters.all { it.kind == IrParameterKind.DispatchReceiver } &&
        getter.returnType.classFqName?.asString() == IMAGE_VECTOR
}

internal const val IMAGE_VECTOR: String = "androidx.compose.ui.graphics.vector.ImageVector"
