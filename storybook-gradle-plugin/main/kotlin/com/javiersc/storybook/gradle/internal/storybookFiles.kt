package com.javiersc.storybook.gradle.internal

import java.io.File

/** The files of the painter that are the same for every project. */
internal val PAINTER_FILES: List<String> =
    listOf(
        "Assets.kt",
        "Backdrop.kt",
        "Main.kt",
        "Messages.kt",
        "PictureIcon.kt",
        "Placeholder.kt",
        "Samples.kt",
        "Slot.kt",
        "TokenPage.kt",
    )

/** The files of Storybook that are the same for every project. */
internal val WEB_FILES: List<String> =
    listOf(
        ".storybook/icons.js",
        ".storybook/list.js",
        ".storybook/main.js",
        ".storybook/manager.js",
        ".storybook/order.js",
        ".storybook/parameters.js",
        ".storybook/picker.js",
        ".storybook/pictures.js",
        ".storybook/popover.js",
        ".storybook/slots.js",
        "story.js",
    )

/** What the plugin has in its resources as `storybook/`[path]. */
internal fun storybookFile(path: String): String {
    val file = StorybookCatalog::class.java.getResource("/storybook/$path")
    return checkNotNull(file) { "The plugin has no file `$path`" }.readText()
}

/** The page of the painter, that loads [linked], the file that Kotlin links. */
internal fun painterHtml(linked: String): String =
    storybookFile("painter/index.html").replace("{{painter}}", linked)

internal fun File.write(path: String, content: String) {
    resolve(path).apply { parentFile.mkdirs() }.writeText(content)
}
