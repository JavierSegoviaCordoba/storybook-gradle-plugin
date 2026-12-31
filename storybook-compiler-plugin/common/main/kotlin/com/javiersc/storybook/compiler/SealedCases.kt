package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.util.parentClassOrNull
import org.jetbrains.kotlin.ir.util.primaryConstructor

/** A case of a sealed type that can be written, by the [name] it has in Storybook. */
internal data class SealedCase(val name: String, val owner: IrClass)

/**
 * The cases of [owner] that the code of the stories can write: the ones of its sealed cases instead
 * of these, and neither the abstract ones nor the ones out of its sight.
 */
internal fun sealedCases(owner: IrClass): List<SealedCase> {
    val cases: List<IrClass> = concrete(owner).distinct().filter(::canBeWritten)
    val repeated: Set<String> =
        cases.groupBy { it.name.asString() }.filterValues { it.size > 1 }.keys
    return cases.map { case ->
        val name: String = case.name.asString()
        // Storybook takes neither dots nor `-` here
        val parent: String? = case.parentClassOrNull?.name?.asString()?.takeIf { name in repeated }
        SealedCase(listOfNotNull(parent, name).joinToString("_"), case)
    }
}

@OptIn(UnsafeDuringIrConstructionAPI::class)
private fun concrete(owner: IrClass): List<IrClass> =
    owner.sealedSubclasses
        .map { it.owner }
        .flatMap { if (it.modality == Modality.SEALED) concrete(it) else listOf(it) }

private fun canBeWritten(case: IrClass): Boolean {
    val constructor = case.primaryConstructor
    val isBuilt: Boolean =
        case.kind == ClassKind.OBJECT ||
            (case.kind == ClassKind.CLASS &&
                case.modality != Modality.ABSTRACT &&
                !case.isInner &&
                constructor != null &&
                constructor.visibility !in HIDDEN)
    return isBuilt && case.withParents().none { it.visibility in HIDDEN }
}

/** Whether another module can write it. */
internal val IrClass.isSeenByAll: Boolean
    get() =
        withParents().all { it.visibility == DescriptorVisibilities.PUBLIC } &&
            (kind == ClassKind.OBJECT ||
                primaryConstructor?.visibility == DescriptorVisibilities.PUBLIC)

private fun IrClass.withParents(): Sequence<IrClass> =
    generateSequence(this) { it.parentClassOrNull }

private val HIDDEN =
    setOf(
        DescriptorVisibilities.PRIVATE,
        DescriptorVisibilities.PRIVATE_TO_THIS,
        DescriptorVisibilities.PROTECTED,
    )
