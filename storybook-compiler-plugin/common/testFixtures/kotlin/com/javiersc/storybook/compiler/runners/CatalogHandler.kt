package com.javiersc.storybook.compiler.runners

import java.io.File
import org.jetbrains.kotlin.test.backend.handlers.AbstractIrHandler
import org.jetbrains.kotlin.test.backend.ir.IrBackendInput
import org.jetbrains.kotlin.test.model.TestModule
import org.jetbrains.kotlin.test.services.TestServices
import org.jetbrains.kotlin.test.services.moduleStructure

/** Compares what the plugin wrote in [catalog] with the `.json` next to the file of the test. */
internal class CatalogHandler(testServices: TestServices, private val catalog: File) :
    AbstractIrHandler(testServices) {

    override fun processModule(module: TestModule, info: IrBackendInput): Unit = Unit

    override fun processAfterAllModules(someAssertionWasFailed: Boolean) {
        val written: List<String> =
            catalog.listFiles().orEmpty().map { portable(it.readText()) }.sorted()
        catalog.deleteRecursively()
        val data: File = testServices.moduleStructure.originalTestDataFiles.first()
        assertions.assertEqualsToFile(
            data.resolveSibling("${data.nameWithoutExtension}.json"),
            written.joinToString("\n") { readable(it) } + "\n",
        )
    }

    /** The folder of the sources is another one in each run: only the name of the file is kept. */
    private fun portable(entry: String): String {
        val start: Int = entry.indexOf(SOURCE) + SOURCE.length
        val end: Int = entry.indexOf('"', start)
        return entry.replaceRange(start, end, entry.substring(start, end).substringAfterLast('/'))
    }

    private fun readable(json: String): String = buildString {
        var depth = 0
        var isText = false
        var isEscaped = false
        for ((index, char) in json.withIndex()) {
            val closes: Boolean = !isText && char in "}]"
            val isEmpty: Boolean =
                !isText && json.getOrNull(index - 1).let { it == '{' || it == '[' }
            if (closes) depth--
            if (!isText && isEmpty != closes && (isEmpty || closes)) line(depth)
            append(char)
            if (!isText && char == ':') append(' ')
            if (!isText && char == ',') line(depth)
            if (!isText && char in "{[") depth++
            if (char == '"' && !isEscaped) isText = !isText
            isEscaped = isText && char == '\\' && !isEscaped
        }
    }

    private fun StringBuilder.line(depth: Int) {
        append('\n').append("  ".repeat(depth))
    }

    private companion object {
        const val SOURCE = "{\"source\":\""
    }
}
