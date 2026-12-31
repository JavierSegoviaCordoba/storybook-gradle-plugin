package com.javiersc.storybook.gradle.internal

import groovy.json.JsonOutput
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import java.io.File
import kotlin.test.Test
import org.junit.jupiter.api.io.TempDir

class StorybookCatalogTest {

    @TempDir private lateinit var folder: File

    @Test
    fun `the uses of every module add up`() {
        val card = "com.example.Card"
        val counted: Map<String, Any> =
            mapOf(
                "uses" to mapOf(card to 2),
                "assetUses" to mapOf("$card#icon" to mapOf("com.example.Icons.bell" to 1)),
            )
        val story: Map<String, Any> = story(parameter("icon", "icon"))
        val catalog =
            StorybookCatalog(
                local = files("local", counted + ("stories" to listOf(story))),
                modules = emptyList(),
                counted = files("cards", counted),
            )

        catalog.stories.single().uses shouldBe 4
        catalog.stories.single().assetUses shouldBe
            mapOf("icon" to mapOf("com-example-Icons-bell" to 2))
    }

    @Test
    fun `the cases of a sealed type are the ones of the file that declares it`() {
        val stale: Map<String, Any> =
            parameter("status", "sealed", "Paid") + ("cases" to listOf(case("Paid")))
        val declared = mapOf("com.example.Status" to listOf(case("Lost"), case("Paid", "3")))
        val catalog =
            StorybookCatalog(
                local = files("local", mapOf("stories" to listOf(story(stale)))),
                modules = files("cards", mapOf("sealed" to declared)),
                counted = emptyList(),
            )

        val status: StorybookParameter = catalog.stories.single().parameters.single()

        status.options shouldBe listOf("Lost", "Paid")
        status.value shouldBe "Paid"
        status.cases.last().fields.single().value shouldBe "3"
    }

    @Test
    fun `another module only shows what is public`() {
        val hidden = case("Lost") + ("public" to false)
        val status: Map<String, Any> = parameter("status", "sealed", "Lost")
        val content: Map<String, Any> =
            mapOf(
                "stories" to
                    listOf(
                        story(status),
                        story() + mapOf("public" to false, "function" to "Hidden"),
                    ),
                "sealed" to mapOf("com.example.Status" to listOf(hidden, case("Paid"))),
            )

        val seen = StorybookCatalog(emptyList(), files("cards", content), emptyList())
        val own = StorybookCatalog(files("local", content), emptyList(), emptyList())

        seen.stories.map { it.function } shouldBe listOf("Card")
        seen.stories.single().parameters.single().value shouldBe "Paid"
        own.stories.map { it.function } shouldBe listOf("Card", "Hidden")
        own.stories.first().parameters.single().value shouldBe "Lost"
    }

    @Test
    fun `an error says the file of the code`() {
        val wrong = files("local", mapOf("errors" to listOf("'Card' is private.")))

        val message: String =
            shouldThrow<IllegalStateException> {
                    StorybookCatalog(wrong, emptyList(), emptyList())
                }
                .message
                .orEmpty()

        message shouldBe "${folder.resolve("Card.kt")}: 'Card' is private."
    }

    @Test
    fun `a catalog of another version is an error`() {
        val catalog: File = folder.resolve("old").apply { mkdirs() }
        catalog.resolve("a.json").writeText("""{"source":"../Card.kt","stories":[]}""")

        shouldThrow<IllegalStateException> {
                StorybookCatalog(catalogFiles(listOf(catalog)), emptyList(), emptyList())
            }
            .message
            .orEmpty() shouldContain "is not as expected"
    }

    /** What the compiler writes of a file in the module [name], with nothing but [content]. */
    private fun files(name: String, content: Map<String, Any>): List<CatalogFile> {
        val catalog: File = folder.resolve(name).apply { mkdirs() }
        val lists = listOf("stories", "themes", "assets", "tokens", "errors")
        val maps = listOf("uses", "assetUses", "sealed")
        val whole: Map<String, Any> =
            mapOf("source" to "../Card.kt") +
                lists.associateWith { emptyList<Any>() } +
                maps.associateWith { emptyMap<String, Any>() } +
                content
        catalog.resolve("a.json").writeText(JsonOutput.toJson(whole))
        return catalogFiles(listOf(catalog))
    }

    private fun story(vararg parameters: Map<String, Any>): Map<String, Any> =
        mapOf(
            "package" to "com.example",
            "function" to "Card",
            "kotlin" to "com.example.Card",
            "public" to true,
            "group" to "",
            "name" to "",
            "address" to "",
            "parameters" to parameters.toList(),
            "screen" to false,
            "code" to "fun Card() = Unit",
            "kdoc" to mapOf("description" to "", "parameters" to emptyMap<String, String>()),
        )

    private fun parameter(name: String, type: String, value: String = ""): Map<String, Any> =
        mapOf(
            "name" to name,
            "kotlin" to name,
            "type" to type,
            "value" to value,
            "enum" to if (type == "sealed") "com.example.Status" else "",
            "options" to emptyList<String>(),
            "written" to emptyList<String>(),
            "arguments" to 0,
            "sample" to "",
            "changes" to "",
            "nullable" to false,
            "slot" to false,
            "cases" to emptyList<Any>(),
        )

    private fun case(name: String, vararg amounts: String): Map<String, Any> =
        mapOf(
            "name" to name,
            "kotlin" to "com.example.Status.$name",
            "written" to "Status.$name",
            "sample" to "com.example.Status.$name()",
            "public" to true,
            "fixed" to emptyList<String>(),
            "fields" to amounts.map { parameter("amount", "int", it) },
        )
}
