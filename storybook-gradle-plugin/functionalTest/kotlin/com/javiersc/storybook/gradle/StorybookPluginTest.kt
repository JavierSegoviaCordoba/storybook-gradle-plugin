package com.javiersc.storybook.gradle

import com.javiersc.gradle.testkit.test.extensions.GradleTestKitTest
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import java.io.File
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Test

/** Generates, compiles and links the painter of invented projects. */
internal class StorybookPluginTest : GradleTestKitTest() {

    @Test
    fun `what is generated of a project is linked`() =
        project("one-module") {
            val linked = run(LINK, "storybookResources")

            linked.task(":$LINK")?.outcome shouldBe TaskOutcome.SUCCESS
            file("build/storybook/web/public/composeResources")
                .walkTopDown()
                .single { it.isFile }
                .readText() shouldContain "John Doe"
            story("com.example.OrderCard") shouldContain "id: 'order-card'"
            story("com.example.OrderCard") shouldContain "An order that is fun to read."
            // Nothing says that the file of another module, or of the system, is there
            catalog().filter { projectDir.name in it }.shouldBeEmpty()
        }

    @Test
    fun `compiling only what changed keeps what the other files have`() =
        project("one-module") {
            run("storybookGenerate")
            val before: String = story("com.example.OrderCard")
            val components: File = file("src/commonMain/kotlin/com/example/Components.kt")
            components.writeText(components.readText().replace("fun to read", "easy to read"))

            run("storybookGenerate")

            story("com.example.OrderCard") shouldBe before.replace("fun to read", "easy to read")
        }

    @Test
    fun `the stories of a file that was removed are not shown`() =
        project("one-module") {
            val extra: File = file("src/commonMain/kotlin/com/example/Extra.kt")
            extra.writeText(EXTRA)
            run("storybookGenerate")
            file("$STORIES/com.example.Extra.stories.js").exists() shouldBe true
            extra.delete()

            run("storybookGenerate")

            file("$STORIES/com.example.Extra.stories.js").exists() shouldBe false
        }

    @Test
    fun `the cache serves in another folder`() =
        project("one-module") {
            val copy: File = projectDir.resolveSibling("copy")
            projectDir.copyRecursively(copy)
            val cache: File = projectDir.resolveSibling("cache")
            val settings = "\nbuildCache { local { directory = file(\"../cache\") } }\n"
            projectDir.resolve("settings.gradle.kts").appendText(settings)
            copy.resolve("settings.gradle.kts").appendText(settings)
            run(COMPILE, "--build-cache")
            cache.exists() shouldBe true

            val other = withProjectDir(copy).run(COMPILE, "--build-cache")

            other.task(":$COMPILE")?.outcome shouldBe TaskOutcome.FROM_CACHE
            val catalog: File = copy.resolve("build/storybook/catalog")
            catalog.listFiles().orEmpty().size shouldBe catalog().size
        }

    @Test
    fun `the aggregator links what the other modules let it see`() =
        project("many-modules") {
            val linked = run(":storybook:$LINK", ":server:printAndroidClasspath")

            linked.task(":storybook:$LINK")?.outcome shouldBe TaskOutcome.SUCCESS
            linked.output shouldContain "android: storybook-runtime-jvm"
            val card: String = story("com.example.cards.OrderCard", module = "storybook/")
            card shouldContain "\"status-Paid-amount\":3"
            card shouldNotContain "Lost"
        }

    private fun project(name: String, test: GradleRunner.() -> Unit) {
        gradleTestKitTest(name) { test() }
    }

    /** Runs the [arguments], with the repository of what the plugin adds by its coordinates. */
    // TODO: `GradleTestKitTest` writes this property since the version after 1.0.0-alpha.36
    private fun GradleRunner.run(vararg arguments: String): BuildResult =
        withArguments(
                arguments.toList() +
                    "-PpluginUnderTestRepository=${System.getProperty(REPOSITORY)}" +
                    "--stacktrace"
            )
            .build()

    private fun GradleRunner.file(path: String): File = projectDir.resolve(path)

    private fun GradleRunner.story(id: String, module: String = ""): String =
        file("$module$STORIES/$id.stories.js").readText()

    private fun GradleRunner.catalog(): List<String> =
        file("build/storybook/catalog").listFiles().orEmpty().map(File::readText)

    private companion object {
        const val COMPILE = "compileKotlinWasmJs"
        const val LINK = "compileStorybookDevelopmentExecutableKotlinWasmJs"
        const val REPOSITORY = "com.autonomousapps.plugin-under-test.repo"
        const val STORIES = "build/storybook/web/source/stories"
        const val EXTRA =
            "package com.example\n\n" +
                "@com.javiersc.storybook.StoryComponent\n" +
                "@androidx.compose.runtime.Composable\n" +
                "fun Extra() = Unit\n"
    }
}
