package com.javiersc.storybook.compiler

import java.io.File
import java.nio.file.Path
import java.security.MessageDigest
import kotlin.io.path.absolute
import kotlin.io.path.invariantSeparatorsPathString
import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.util.hasAnnotation
import org.jetbrains.kotlin.name.FqName

/** Writes the stories of each source file, so compiling only some files keeps the others. */
internal class StoryCatalog(private val catalog: File) : IrGenerationExtension {

    override fun generate(moduleFragment: IrModuleFragment, pluginContext: IrPluginContext) {
        moduleFragment.files.forEach { write(it, pluginContext) }
    }

    private fun write(file: IrFile, pluginContext: IrPluginContext) {
        val source: String = pathFromCatalog(File(file.fileEntry.name))
        val errors: MutableList<String> = mutableListOf()
        val report: Report = { message -> errors += message }
        val parameters = StoryParameters(pluginContext.finderForSource(file), report)
        val reader = StoryReader(parameters, report)
        val functions: List<IrSimpleFunction> =
            file.declarations.filterIsInstance<IrSimpleFunction>()
        fun annotated(annotation: FqName): List<IrSimpleFunction> = functions.filter {
            it.hasAnnotation(annotation)
        }
        reportNested(file, report)
        val stories: List<String> =
            (annotated(StoryIds.component) + annotated(StoryIds.screen))
                .distinct()
                .mapNotNull(reader::read)
        val themes: List<String> = annotated(StoryIds.theme).mapNotNull(reader::readTheme)
        val lists: Map<String, List<String>> =
            mapOf(
                "stories" to stories,
                "themes" to themes,
                "assets" to storyAssets(file),
                "tokens" to storyTokens(file),
                "errors" to errors.map { it.json() },
            )
        val maps: Map<String, Map<String, String>> =
            mapOf(
                "uses" to storyUses(file),
                "assetUses" to storyAssetUses(file),
                "sealed" to storySealed(file),
            )
        val entry = File(catalog, "${source.sha1()}.json")
        if (lists.values.all { it.isEmpty() } && maps.values.all { it.isEmpty() }) {
            entry.delete()
            return
        }
        catalog.mkdirs()
        entry.writeText(
            jsonObject(
                mapOf("source" to source.json()) +
                    lists.mapValues { jsonArray(it.value) } +
                    maps.mapValues { jsonObject(it.value) }
            )
        )
    }

    /** The path of [source] from the catalog, so what is written serves in any other folder. */
    private fun pathFromCatalog(source: File): String {
        val from: Path = catalog.toPath().absolute().normalize()
        val to: Path = source.toPath().absolute().normalize()
        // Two disks of Windows have no path between them
        val path: Path = if (from.root == to.root) from.relativize(to) else to
        return path.invariantSeparatorsPathString
    }

    private fun String.sha1(): String =
        MessageDigest.getInstance("SHA-1").digest(toByteArray()).joinToString("") {
            "%02x".format(it)
        }
}
