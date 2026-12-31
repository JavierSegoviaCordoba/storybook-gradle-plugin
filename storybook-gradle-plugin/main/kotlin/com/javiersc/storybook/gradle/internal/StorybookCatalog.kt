package com.javiersc.storybook.gradle.internal

/**
 * What the compiler found, put together.
 *
 * @param local what this project has, whose `internal` declarations the painter sees too.
 * @param modules what the modules have whose components are also shown, only the public ones.
 * @param counted what any module whose code counts has.
 */
internal class StorybookCatalog(
    private val local: List<CatalogFile>,
    private val modules: List<CatalogFile>,
    private val counted: List<CatalogFile>,
) {
    /** The cases of each sealed type, by its name. */
    private val sealed: Map<String, List<StorybookCase>> =
        sealed(modules).mapValues { (_, cases) -> cases.filter { it.isPublic } } + sealed(local)

    init {
        val errors: List<String> =
            (local + modules).flatMap { file ->
                file.content.texts("errors").map { "${file.source}: $it" }
            }
        check(errors.isEmpty()) { errors.joinToString("\n") }
    }

    val assets: List<StorybookAsset> =
        seen("assets")
            .map {
                StorybookAsset(
                    name = it.text("name"),
                    call = it.text("call"),
                    type = it.text("type"),
                    kotlin = it.text("kotlin"),
                    written = it.text("written"),
                )
            }
            .sortedBy { it.name }

    val stories: List<StorybookStory> = run {
        val uses: Map<String, Int> = storyUses(local + counted)
        val assetUses: Map<String, Map<String, Int>> = storyAssetUses(local + counted)
        seen("stories").map { story(it, uses, assetUses) }.sortedBy { it.id }
    }

    val theme: StorybookTheme? = run {
        val themes: List<StorybookTheme> =
            seen("themes").map { theme ->
                StorybookTheme(
                    function = theme.text("kotlin"),
                    content = theme.text("content"),
                    parameters = theme.entries("parameters").map { it.parameter(sealed) },
                )
            }
        check(themes.size <= 1) {
            "There can be only one @StoryTheme: ${themes.joinToString { it.function }}."
        }
        themes.singleOrNull()
    }

    val tokens: List<StorybookTokens> =
        (local + modules)
            .flatMap { it.content.entries("tokens") }
            .map { group ->
                val tokens: List<StorybookToken> =
                    group.entries("tokens").map { StorybookToken(it.text("name"), it.text("read")) }
                StorybookTokens(group.text("name"), tokens)
            }
            .sortedBy { it.name }

    /** What the painter can call: all of this project, and what the other modules let it. */
    private fun seen(key: String): List<CatalogEntry> =
        local.flatMap { it.content.entries(key) } +
            modules.flatMap { it.content.entries(key) }.filter { it.flag("public") }

    private fun story(
        story: CatalogEntry,
        uses: Map<String, Int>,
        assetUses: Map<String, Map<String, Int>>,
    ): StorybookStory {
        val id = "${story.text("package")}.${story.text("function")}"
        val kdoc: CatalogEntry = story.entry("kdoc")
        val described: CatalogEntry = kdoc.entry("parameters")
        val parameters: List<StorybookParameter> =
            story.entries("parameters").map { it.parameter(sealed) }
        return StorybookStory(
            packageName = story.text("package"),
            function = story.text("function"),
            kotlin = story.text("kotlin"),
            group = story.text("group"),
            name = story.text("name"),
            address = story.text("address"),
            parameters = parameters,
            isScreen = story.flag("screen"),
            code = story.text("code"),
            kdoc = Kdoc(kdoc.text("description"), described.keys.associateWith(described::text)),
            uses = uses[id] ?: 0,
            assetUses = parameters.associate { it.name to assetUses["$id#${it.name}"].orEmpty() },
        )
    }

    private fun sealed(files: List<CatalogFile>): Map<String, List<StorybookCase>> =
        files
            .map { it.content.entry("sealed") }
            .flatMap { types ->
                types.keys.map { type -> type to types.entries(type).map(CatalogEntry::case) }
            }
            .toMap()
}
