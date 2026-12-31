package com.javiersc.storybook.gradle.internal

import java.io.File
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.OutputFiles
import org.gradle.work.DisableCachingByDefault

/** Installs Storybook, with the exact versions of the lock of the plugin. */
@DisableCachingByDefault(because = "npm has its own cache")
internal abstract class StorybookInstallTask : StorybookNpmTask() {

    @get:Input
    val packages: Map<String, String> =
        listOf("package.json", "package-lock.json").associateWith { storybookFile("npm/$it") }

    /** The files of [packages], where npm reads them. */
    @get:OutputFiles
    val written: List<File>
        get() = packages.keys.map { directory.get().asFile.resolve(it) }

    /** What npm writes when everything is installed. */
    @get:OutputFile abstract val installed: RegularFileProperty

    init {
        arguments.set(listOf("ci", "--no-audit", "--no-fund"))
        installed.convention(directory.file("node_modules/.package-lock.json"))
    }

    override fun run() {
        for ((name, content) in packages) directory.get().asFile.write(name, content)
        super.run()
    }
}
