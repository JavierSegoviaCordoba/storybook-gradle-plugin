package com.javiersc.storybook.gradle.internal

import java.io.File
import javax.inject.Inject
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import org.gradle.work.DisableCachingByDefault

/** Runs npm in the folder of Storybook. */
@DisableCachingByDefault(because = "npm has its own cache, and `run dev` never ends")
public abstract class StorybookNpmTask : DefaultTask() {

    /** The Node of Kotlin, or `node` when the build uses the one of the machine. */
    @get:Input public abstract val node: Property<String>

    @get:Input public abstract val arguments: ListProperty<String>

    @get:Internal public abstract val directory: DirectoryProperty

    @get:Inject protected abstract val exec: ExecOperations

    @TaskAction
    public open fun run() {
        val node = File(node.get())
        exec.exec { spec ->
            spec.workingDir = directory.get().asFile
            spec.commandLine(npm(node) + arguments.get())
            // The scripts of npm look for `node` in the path
            val home = node.parentFile ?: return@exec
            val path = spec.environment.keys.firstOrNull { it.equals("PATH", ignoreCase = true) }
            val key = path ?: "PATH"
            spec.environment(
                key,
                "$home${File.pathSeparator}${spec.environment[key]?.toString().orEmpty()}",
            )
        }
    }

    private fun npm(node: File): List<String> {
        val windows = System.getProperty("os.name").startsWith("Windows")
        val home = node.parentFile ?: return listOf(if (windows) "npm.cmd" else "npm")
        // Windows ships npm next to node, the others in `lib`, above `bin`
        val cli =
            listOf(home, home.parentFile.resolve("lib"))
                .map { it.resolve("node_modules/npm/bin/npm-cli.js") }
                .firstOrNull(File::isFile)
        checkNotNull(cli) { "Storybook needs npm and there is none next to $node" }
        return listOf(node.absolutePath, cli.absolutePath)
    }
}
