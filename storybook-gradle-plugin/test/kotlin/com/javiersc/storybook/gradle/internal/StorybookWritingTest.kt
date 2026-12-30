package com.javiersc.storybook.gradle.internal

import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import java.io.File
import kotlin.test.Test

class StorybookWritingTest {

    @Test
    fun `the folders leave out the common prefix but keep the last part`() {
        listOf(story("com.example.inputs"), story("com.example.cards"))
            .commonPackagePrefix() shouldBe "com.example"
        listOf(story("com.example.inputs")).commonPackagePrefix() shouldBe "com.example"
    }

    @Test
    fun `components and screens have their own root in the sidebar`() {
        val component: StorybookStory = story("com.example.cards").copy(group = "Cards")

        component.title("com.example") shouldBe "Components/Cards/" + component.shownName
        component.copy(isScreen = true).title("com.example") shouldContain "Screens/Cards/"
    }

    @Test
    fun `the boxes of the filter say how much a component is used`() {
        val component: StorybookStory = story("com.example")

        component.tags(counted = false) shouldBe emptyList()
        component.tags(counted = true) shouldBe listOf("Unused")
        component.copy(uses = 9).tags(counted = true) shouldBe listOf("Used")
        component.copy(uses = 10).tags(counted = true) shouldBe listOf("Used", "Used 10+ times")
    }

    @Test
    fun `the picker is told which icons a parameter receives and how many times`() {
        val used: Map<String, Int> = mapOf("com-example-Icons-bell" to 2)
        val component: StorybookStory =
            story("com.example", parameter("icon", "icon")).copy(assetUses = mapOf("icon" to used))

        storyJs(component, "com", listOf(component)) shouldContain
            "\"used\":{\"com-example-Icons-bell\":2}"
        componentsJs(listOf(component), "com") shouldContain
            "\"used\":{\"com-example-Icons-bell\":2}"
    }

    @Test
    fun `the uses of the icons of every catalog add up`() {
        val source: String = File.createTempFile("Source", ".kt").apply { deleteOnExit() }.path
        val counted: Map<String, Any> =
            mapOf(
                "source" to source,
                "assetUses" to
                    mapOf("com.example.Card#icon" to mapOf("com.example.Icons.bell" to 1)),
            )

        storyAssetUses(listOf(counted, counted), emptyList()) shouldBe
            mapOf("com.example.Card#icon" to mapOf("com-example-Icons-bell" to 2))
    }

    @Test
    fun `a screen is not offered for a slot`() {
        val screen: StorybookStory = story("com.example").copy(function = "Home", isScreen = true)

        val components: String = componentsJs(listOf(story("com.example"), screen), "com")

        components shouldNotContain "Home"
    }

    @Test
    fun `each kind of parameter is passed to the component`() {
        val painter: String =
            painterKotlin(
                listOf(
                    story(
                        "com.example",
                        parameter("title", "string", value = "a \"quote\" \$"),
                        parameter("onPick", "action", arguments = 2),
                        parameter("content", "sample", samples = listOf("{ Slot(\"content\") }")),
                    )
                ),
                theme = null,
            )

        painter shouldContain """title = values["title"] ?: "a \"quote\" \$","""
        painter shouldContain "onPick = { a0, a1 -> act(values.told(\"onPick\")"
        painter shouldContain """content = { Slot("content") },"""
    }

    @Test
    fun `the parameters of the theme are chosen in the top bar`() {
        val theme =
            StorybookTheme(
                function = "com.example.Theme",
                content = "content",
                parameters =
                    listOf(
                        parameter(
                            "mode",
                            "enum",
                            value = "Light",
                            enumClass = "com.example.Mode",
                            options = listOf("Light", "Dark"),
                        )
                    ),
            )

        previewJs(docs = false, theme = theme) shouldContain "\"theme_mode\""
        painterKotlin(emptyList(), theme) shouldContain
            """mode = com.example.Mode.valueOf(values["theme_mode"] ?: "Light"),"""
    }

    @Test
    fun `the pages of documentation can be left out`() {
        previewJs(docs = true, theme = null) shouldContain "autodocs"
        previewJs(docs = false, theme = null) shouldNotContain "autodocs"
    }

    private fun story(packageName: String, vararg parameters: StorybookParameter) =
        StorybookStory(packageName, "Card", "", "", parameters.toList(), code = "")

    private fun parameter(
        name: String,
        type: String,
        value: String = "",
        enumClass: String = "",
        options: List<String> = emptyList(),
        arguments: Int = 0,
        samples: List<String> = emptyList(),
    ) = StorybookParameter(name, type, value, enumClass, options, arguments, samples)

    @Test
    fun `the KDoc describes the component and its parameters`() {
        val code =
            """
            |/**
            | * A switch.
            | *
            | * @param checked whether it
            | *   is on
            | */
            |fun A()
            """
                .trimMargin()
        val kdoc: Kdoc = kdocOf(code)

        kdoc.description shouldBe "A switch."
        kdoc.parameters shouldBe mapOf("checked" to "whether it is on")
    }
}
