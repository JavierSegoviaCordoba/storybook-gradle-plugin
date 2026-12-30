package com.javiersc.storybook.compiler

import java.io.File
import java.security.MessageDigest
import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.util.hasAnnotation
import org.jetbrains.kotlin.ir.util.kotlinFqName
import org.jetbrains.kotlin.name.FqName

/** Writes the stories of each source file, so compiling only some files keeps the others. */
internal class StoryCatalog(private val catalog: File) : IrGenerationExtension {

    override fun generate(moduleFragment: IrModuleFragment, pluginContext: IrPluginContext) {
        val providers: Map<FqName, IrSimpleFunction> =
            moduleFragment.files
                .flatMap { it.declarations.filterIsInstance<IrSimpleFunction>() }
                .filter { it.parameters.isEmpty() }
                .associateBy { it.kotlinFqName }
        moduleFragment.files.forEach { write(it, providers) }
    }

    private fun write(file: IrFile, providers: Map<FqName, IrSimpleFunction>) {
        val path: String = file.fileEntry.name
        val errors: MutableList<String> = mutableListOf()
        val packageName: String = file.packageFqName.asString()
        val reader = StoryReader(providers)
        val report: Report = { message -> errors += "$path: $message" }
        val functions: List<IrSimpleFunction> =
            file.declarations.filterIsInstance<IrSimpleFunction>()
        fun annotated(annotation: FqName): List<IrSimpleFunction> = functions.filter {
            it.hasAnnotation(annotation)
        }
        val stories: List<String> =
            (annotated(StoryIds.component) + annotated(StoryIds.screen)).mapNotNull {
                reader.read(packageName, it, report)
            }
        val themes: List<String> =
            annotated(StoryIds.theme).mapNotNull { reader.readTheme(packageName, it, report) }
        val assets: List<String> = storyAssets(file)
        val tokens: List<String> = storyTokens(file)
        val uses: List<String> = storyUses(file)
        val assetUses: List<String> = storyAssetUses(file)
        val entry = File(catalog, "${path.sha1()}.json")
        val found = listOf(stories, themes, errors, assets, tokens, uses, assetUses)
        if (found.all { it.isEmpty() }) {
            entry.delete()
            return
        }
        catalog.mkdirs()
        entry.writeText(
            """{"source":${path.json()},"stories":[${stories.joinToString(",")}],""" +
                """"themes":[${themes.joinToString(",")}],""" +
                """"assets":[${assets.joinToString(",")}],""" +
                """"tokens":[${tokens.joinToString(",")}],""" +
                """"uses":{${uses.joinToString(",")}},""" +
                """"assetUses":{${assetUses.joinToString(",")}},""" +
                """"errors":[${errors.joinToString(",") { it.json() }}]}"""
        )
    }

    private fun String.sha1(): String =
        MessageDigest.getInstance("SHA-1").digest(toByteArray()).joinToString("") {
            "%02x".format(it)
        }
}
