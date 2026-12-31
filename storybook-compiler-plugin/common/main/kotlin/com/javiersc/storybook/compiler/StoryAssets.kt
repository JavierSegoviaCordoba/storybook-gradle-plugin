package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrParameterKind
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.util.kotlinFqName
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.render

/**
 * The icons and images of [file], as JSON: its properties that are an `ImageVector` or a `Painter`,
 * at the top level or in an object, that the code of the stories can read.
 */
@OptIn(UnsafeDuringIrConstructionAPI::class)
internal fun storyAssets(file: IrFile): List<String> =
    file.declarations.flatMap(::properties).mapNotNull { property ->
        val kind: String = kind(property) ?: return@mapNotNull null
        val owner: IrClass? = property.parent as? IrClass
        val call: FqName = (owner?.kotlinFqName ?: file.packageFqName).child(property.name)
        val written: String =
            listOfNotNull(owner?.shortName, property.name.render()).joinToString(".")
        jsonObject(
            "name" to property.name.asString().json(),
            "call" to call.asString().json(),
            "kotlin" to call.render().json(),
            "written" to written.json(),
            "type" to kind.json(),
            "public" to "${isPublic(property)}",
        )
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

/** `icon` or `image`, or null when it is neither or can't be read. */
private fun kind(property: IrProperty): String? {
    val getter = property.getter
    val isRead: Boolean =
        property.visibility != DescriptorVisibilities.PRIVATE &&
            getter?.parameters?.all { it.kind == IrParameterKind.DispatchReceiver } == true
    return when (getter?.returnType?.fqName.takeIf { isRead }) {
        IMAGE_VECTOR -> "icon"
        PAINTER -> "image"
        else -> null
    }
}

private fun isPublic(property: IrProperty): Boolean =
    property.visibility == DescriptorVisibilities.PUBLIC &&
        (property.parent as? IrClass)?.visibility.let {
            it == null || it == DescriptorVisibilities.PUBLIC
        }

internal const val IMAGE_VECTOR: String = "androidx.compose.ui.graphics.vector.ImageVector"

internal const val PAINTER: String = "androidx.compose.ui.graphics.painter.Painter"
