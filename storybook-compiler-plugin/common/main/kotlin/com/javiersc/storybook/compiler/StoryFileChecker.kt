package com.javiersc.storybook.compiler

import java.io.File
import java.security.MessageDigest
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.fir.analysis.checkers.MppCheckerKind
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirFileChecker
import org.jetbrains.kotlin.fir.declarations.DirectDeclarationsAccess
import org.jetbrains.kotlin.fir.declarations.FirFile
import org.jetbrains.kotlin.fir.declarations.FirNamedFunction
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.name.ClassId

/** Writes the stories of each source file, so compiling only some files keeps the others. */
internal class StoryFileChecker(private val catalog: File) : FirFileChecker(MppCheckerKind.Common) {

    @OptIn(DirectDeclarationsAccess::class)
    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirFile) {
        val path: String = declaration.sourceFile?.path ?: return
        val errors: MutableList<String> = mutableListOf()
        val packageName: String = declaration.packageDirective.packageFqName.asString()
        val reader = StoryReader(context.session)
        val report: Report = { message -> errors += "$path: $message" }
        val functions: List<FirNamedFunction> =
            declaration.declarations.filterIsInstance<FirNamedFunction>()
        fun annotated(annotation: ClassId): List<FirNamedFunction> = functions.filter {
            it.hasAnnotation(annotation, context.session)
        }
        val stories: List<String> =
            annotated(StoryIds.component).mapNotNull { reader.read(packageName, it, report) }
        val themes: List<String> =
            annotated(StoryIds.theme).mapNotNull { reader.readTheme(packageName, it, report) }
        val entry = File(catalog, "${path.sha1()}.json")
        if (stories.isEmpty() && themes.isEmpty() && errors.isEmpty()) {
            entry.delete()
            return
        }
        catalog.mkdirs()
        entry.writeText(
            """{"source":${path.json()},"stories":[${stories.joinToString(",")}],""" +
                """"themes":[${themes.joinToString(",")}],""" +
                """"errors":[${errors.joinToString(",") { it.json() }}]}"""
        )
    }

    private fun String.sha1(): String =
        MessageDigest.getInstance("SHA-1").digest(toByteArray()).joinToString("") {
            "%02x".format(it)
        }
}
