package com.javiersc.storybook.gradle.internal

import java.io.File
import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/** Writes, from the stories that the compiler read, what paints them and what Storybook reads. */
@DisableCachingByDefault(because = "It is fast")
internal abstract class StorybookGenerateTask : DefaultTask() {

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val catalog: DirectoryProperty

    /** The catalogs of the other modules whose code counts too. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val usages: ConfigurableFileCollection

    /** The catalogs of the modules whose components are shown too. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val modules: ConfigurableFileCollection

    @get:Input @get:Optional abstract val packagePrefix: Property<String>

    @get:Input abstract val docs: Property<Boolean>

    @get:Input abstract val components: Property<Boolean>

    @get:Input abstract val screens: Property<Boolean>

    @get:Input abstract val tokens: Property<Boolean>

    /** The file that Kotlin links, which the page of the painter loads. */
    @get:Input abstract val linkedFile: Property<String>

    /** Where Kotlin puts what it links, that Vite packs. */
    @get:Input abstract val linkedFolder: Property<String>

    /** The Kotlin of the painter. */
    @get:OutputDirectory abstract val painterKotlin: DirectoryProperty

    /** The page of the painter. */
    @get:OutputDirectory abstract val painterResources: DirectoryProperty

    /** What Storybook reads. */
    @get:OutputDirectory abstract val web: DirectoryProperty

    @TaskAction
    fun generate() {
        val catalog =
            StorybookCatalog(
                local = catalogFiles(listOf(catalog.get().asFile)),
                modules = catalogFiles(modules.files),
                counted = catalogFiles(usages.files),
            )
        val stories: List<StorybookStory> =
            catalog.stories.filter { if (it.isScreen) screens.get() else components.get() }
        check(stories.isNotEmpty()) {
            "There is nothing to show: put @StoryComponent on a composable of this project, or " +
                "@StoryScreen with `storybook { screens(true) }`."
        }
        checkNames(stories)
        checkAddresses(stories)
        val groups: List<StorybookTokens> = if (tokens.get()) catalog.tokens else emptyList()
        writePainter(painterKotlin(stories, catalog.theme, catalog.assets, groups))
        writeWeb(stories, catalog, groups)
    }

    private fun writePainter(stories: String) {
        val kotlin: File = painterKotlin.emptied()
        for (file in PAINTER_FILES) kotlin.write(file, storybookFile("painter/$file"))
        kotlin.write("Stories.kt", stories)
        painterResources.emptied().write("index.html", painterHtml(linkedFile.get()))
    }

    private fun writeWeb(
        stories: List<StorybookStory>,
        catalog: StorybookCatalog,
        groups: List<StorybookTokens>,
    ) {
        val folder: File = web.emptied()
        val assets: List<StorybookAsset> = catalog.assets
        val prefix: String = packagePrefix.orNull ?: stories.commonPackagePrefix()
        val isCounted: Boolean = stories.any { it.uses > 0 }
        for (file in WEB_FILES) folder.write(file, storybookFile("web/$file"))
        folder.write("painter.vite.js", painterViteJs(linkedFolder.get()))
        folder.write(".storybook/preview.js", previewJs(docs.get(), catalog.theme))
        folder.write(
            ".storybook/components.js",
            componentsJs(stories, prefix, assets) + assetsJs(assets),
        )
        folder.write(".storybook/uses.js", usesJs(stories, prefix))
        for (group in groups) {
            folder.write("stories/tokens.${group.name}.stories.js", tokensJs(group))
        }
        for (story in stories) {
            folder.write(
                "stories/${story.id}.stories.js",
                storyJs(story, prefix, stories, assets, isCounted),
            )
        }
    }

    private fun DirectoryProperty.emptied(): File =
        get().asFile.apply {
            deleteRecursively()
            mkdirs()
        }
}
