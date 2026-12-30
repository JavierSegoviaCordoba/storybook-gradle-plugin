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

    @get:Input abstract val module: Property<String>

    /** Where Kotlin puts what it links, that Vite packs. */
    @get:Input abstract val linked: Property<String>

    @get:OutputDirectory abstract val generated: DirectoryProperty

    @get:OutputDirectory abstract val web: DirectoryProperty

    @TaskAction
    fun generate() {
        val stories: List<StorybookStory> =
            read().filter { if (it.isScreen) screens.get() else components.get() }
        check(stories.isNotEmpty()) {
            "There is nothing to show: put @StoryComponent on a composable of this project, or " +
                "@StoryScreen with `storybook { screens(true) }`."
        }
        checkAddresses(stories)
        val theme: StorybookTheme? = theme()
        val assets: List<StorybookAsset> =
            entries()
                .flatMap { it.maps("assets") }
                .map {
                    StorybookAsset(
                        name = it.text("name"),
                        call = it.text("call"),
                        type = it.text("type"),
                    )
                }
                .sortedBy { it.name }
        val groups: List<StorybookTokens> = if (tokens.get()) tokenGroups() else emptyList()
        val generatedFolder: File = generated.get().asFile.apply { deleteRecursively() }
        generatedFolder.write(
            "kotlin/StorybookPainter.kt",
            painterKotlin(stories, theme, assets, groups),
        )
        generatedFolder.write("resources/index.html", painterHtml(module.get()))
        val webFolder: File = web.get().asFile
        webFolder.resolve("stories").deleteRecursively()
        webFolder.write("package.json", PACKAGE_JSON)
        webFolder.write("painter.vite.js", painterViteJs(linked.get()))
        webFolder.write(".storybook/main.js", MAIN_JS)
        webFolder.write(".storybook/preview.js", previewJs(docs.get(), theme))
        webFolder.write(".storybook/manager.js", MANAGER_JS)
        webFolder.write(".storybook/slots.js", SLOTS_JS)
        webFolder.write(".storybook/parameters.js", PARAMETERS_JS)
        webFolder.write(".storybook/picker.js", PICKER_JS)
        webFolder.write(".storybook/popover.js", POPOVER_JS)
        webFolder.write(".storybook/icons.js", ICONS_JS)
        webFolder.write(".storybook/list.js", LIST_JS)
        webFolder.write("story.js", STORY_JS)
        val prefix: String = packagePrefix.orNull ?: stories.commonPackagePrefix()
        webFolder.write(
            ".storybook/components.js",
            componentsJs(stories, prefix) + assetsJs(assets),
        )
        webFolder.write(".storybook/uses.js", usesJs(stories, prefix))
        webFolder.write(".storybook/order.js", ORDER_JS)
        for (group in groups) {
            webFolder.write("stories/tokens.${group.name}.stories.js", tokensJs(group))
        }
        val counted: Boolean = stories.any { it.uses > 0 }
        for (story in stories) {
            webFolder.write(
                "stories/${story.id}.stories.js",
                storyJs(story, prefix, stories, assets, counted),
            )
        }
    }

    private fun read(): List<StorybookStory> {
        val uses: Map<String, Int> =
            storyUses(catalogs(listOf(catalog.get().asFile)), jsonFiles(usages.files))
        val assetUses: Map<String, Map<String, Int>> =
            storyAssetUses(catalogs(listOf(catalog.get().asFile)), jsonFiles(usages.files))
        return entries()
            .flatMap { entry ->
                // The offsets of the compiler count every line ending as one character
                val source: String = File(entry.text("source")).readText().replace("\r\n", "\n")
                entry.maps("stories").map { story -> story to source }
            }
            .map { (story, source) ->
                val id = "${story.text("package")}.${story.text("function")}"
                val parameters: List<StorybookParameter> = story.parameters()
                StorybookStory(
                    packageName = story.text("package"),
                    function = story.text("function"),
                    group = story.text("group"),
                    name = story.text("name"),
                    address = story.text("address"),
                    parameters = parameters,
                    isScreen = story["screen"] == true,
                    code = source.substring(story.number("start"), story.number("end")),
                    uses = uses[id] ?: 0,
                    assetUses =
                        parameters
                            .mapNotNull { p -> assetUses["$id#${p.name}"]?.let { p.name to it } }
                            .toMap(),
                )
            }
            .sortedBy { it.id }
    }

    /** The ones of this project, and what the other modules let it call. */
    private fun entries(): List<Map<*, *>> {
        val local: List<Map<*, *>> = catalogs(listOf(catalog.get().asFile))
        val others: List<Map<*, *>> =
            catalogs(modules.files).map { entry ->
                entry +
                    listOf("stories", "themes", "assets").associateWith { key ->
                        entry.maps(key).filter { it["public"] == true }
                    }
            }
        val entries: List<Map<*, *>> = local + others
        val errors: List<String> = entries.flatMap { it["errors"] as List<*> }.map { "$it" }
        check(errors.isEmpty()) { errors.joinToString("\n") }
        return entries
    }

    private fun Map<*, *>.parameters(): List<StorybookParameter> =
        maps("parameters").map { parameter ->
            StorybookParameter(
                name = parameter.text("name"),
                type = parameter.text("type"),
                value = parameter.text("value"),
                enumClass = parameter.text("enum"),
                options = (parameter["options"] as List<*>).map { "$it" },
                arguments = parameter.number("arguments"),
                samples = (parameter["samples"] as List<*>).map { "$it" },
                nullable = parameter["nullable"] == true,
                isSlot = parameter["slot"] == true,
                cases = parameter.cases(),
            )
        }

    private fun Map<*, *>.cases(): List<StorybookCase> =
        maps("cases").map { case ->
            StorybookCase(
                name = case.text("name"),
                call = case.text("call"),
                fixed = (case["fixed"] as List<*>).map { "$it" },
                fields =
                    case.maps("fields").map { field ->
                        StorybookParameter(
                            name = field.text("name"),
                            type = field.text("type"),
                            value = field.text("value"),
                            enumClass = field.text("enum"),
                            options = (field["options"] as List<*>).map { "$it" },
                            arguments = 0,
                            samples = emptyList(),
                        )
                    },
            )
        }

    private fun tokenGroups(): List<StorybookTokens> =
        entries()
            .flatMap { it.maps("tokens") }
            .map { group ->
                StorybookTokens(
                    name = group.text("name"),
                    tokens =
                        group.maps("tokens").map { token ->
                            StorybookToken(name = token.text("name"), read = token.text("read"))
                        },
                )
            }
            .sortedBy { it.name }

    private fun theme(): StorybookTheme? {
        val themes: List<StorybookTheme> =
            entries()
                .flatMap { it.maps("themes") }
                .map { theme ->
                    StorybookTheme(
                        function = "${theme.text("package")}.${theme.text("function")}",
                        content = theme.text("content"),
                        parameters = theme.parameters(),
                    )
                }
        check(themes.size <= 1) {
            "There can be only one @StoryTheme: ${themes.joinToString { it.function }}."
        }
        return themes.singleOrNull()
    }

    private fun Map<*, *>.text(key: String): String = get(key) as String

    private fun Map<*, *>.number(key: String): Int = (get(key) as Number).toInt()

    private fun Map<*, *>.maps(key: String): List<Map<*, *>> =
        (get(key) as List<*>).map { it as Map<*, *> }

    private fun File.write(path: String, content: String) {
        resolve(path).apply { parentFile.mkdirs() }.writeText(content)
    }
}
