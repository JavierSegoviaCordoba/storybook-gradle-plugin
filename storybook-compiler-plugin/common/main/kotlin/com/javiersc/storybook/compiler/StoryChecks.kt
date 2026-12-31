package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrParameterKind
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.util.hasAnnotation
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.ir.visitors.acceptVoid

/** Whether the code of the stories can call [function]; it tells why not. */
internal fun canBeDrawn(function: IrSimpleFunction, report: Report): Boolean {
    val name: String = function.name.asString()
    val problem: String? =
        when {
            function.visibility == DescriptorVisibilities.PRIVATE ->
                "'$name' is private, so Storybook can't call it. Make it internal or public."
            function.parameters.any { it.kind != IrParameterKind.Regular } ->
                "'$name' needs a receiver or a context, that Storybook doesn't have. Put in " +
                    "Storybook a composable that calls it inside what it needs."
            !function.hasAnnotation(StoryIds.composable) ->
                "'$name' isn't @Composable, so Storybook can't draw it."
            else -> null
        }
    problem?.let(report)
    return problem == null
}

/** Tells the stories of [file] that are inside a class or a function, which are not read. */
internal fun reportNested(file: IrFile, report: Report) {
    file.acceptVoid(
        object : IrVisitorVoid() {
            override fun visitElement(element: IrElement) {
                element.acceptChildrenVoid(this)
            }

            override fun visitSimpleFunction(declaration: IrSimpleFunction) {
                val isStory: Boolean = STORIES.any(declaration::hasAnnotation)
                if (isStory && declaration.parent !is IrFile) {
                    report(
                        "'${declaration.name}' is inside another declaration, and Storybook only " +
                            "shows functions of the top level. Move it out."
                    )
                }
                visitElement(declaration)
            }
        }
    )
}

private val STORIES = listOf(StoryIds.component, StoryIds.screen, StoryIds.theme)
