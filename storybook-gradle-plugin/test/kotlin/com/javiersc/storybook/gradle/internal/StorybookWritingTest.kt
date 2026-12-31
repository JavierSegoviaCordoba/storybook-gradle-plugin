package com.javiersc.storybook.gradle.internal

import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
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
        val bell = StorybookAsset("bell", "com.example.Icons.bell")

        val expected = """"used":{"com-example-Icons-bell":2}"""
        val story: String = storyJs(component, "com", listOf(component), listOf(bell))
        story shouldContain expected
        story shouldContain """args: {"icon":"com-example-Icons-bell"}"""
        componentsJs(listOf(component), "com", listOf(bell)) shouldContain expected
    }

    @Test
    fun `a story only starts with an icon where one is chosen and it is of the project`() {
        val used: Map<String, Int> = mapOf("com-example-Icons-bell" to 2)
        val bell = StorybookAsset("bell", "com.example.Icons.bell")
        val picture: StorybookAsset = bell.copy(type = "image")
        val component: StorybookStory =
            story("com.example", parameter("title", "string", value = "Porto"), slot, icon)
                .copy(assetUses = listOf("title", "content", "icon").associateWith { used })

        val expected = """args: {"title":"Porto","content":"","icon":""}"""
        storyJs(component, "com", emptyList(), emptyList()) shouldContain expected
        storyJs(component, "com", emptyList(), listOf(picture)) shouldContain expected
        storyJs(component, "com", emptyList(), listOf(bell)) shouldContain
            """args: {"title":"Porto","content":"","icon":"com-example-Icons-bell"}"""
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
                        parameter("content", "sample", sample = "{ Slot(\"content\") }"),
                        parameter("class", "string").copy(kotlin = "`class`"),
                    )
                ),
                theme = null,
            )

        painter shouldContain """title = values["title"] ?: "a \"quote\" \$","""
        painter shouldContain "onPick = { a0, a1 -> act(values.told(\"onPick\")"
        painter shouldContain """content = { Slot("content") },"""
        painter shouldContain """`class` = values["class"] ?: "","""
    }

    @Test
    fun `a text of several lines is still one literal`() {
        val several: StorybookParameter = parameter("title", "string", value = "Line 1\nLine 2")

        several.argument() shouldBe """values["title"] ?: "Line 1\u000aLine 2""""
    }

    @Test
    fun `a sealed type without a chosen case has the one of its value`() {
        val status: StorybookParameter =
            parameter("status", "sealed", value = "Paid")
                .copy(
                    cases = listOf(case("Pending"), case("Paid", parameter("amount", "int", "3")))
                )

        status.argument() shouldBe
            """when (values["status"] ?: "Paid") { "Paid" -> com.example.Status.Paid(""" +
                """amount = (values["status-Paid-amount"] ?: "3").toIntOrNull() ?: 0); """ +
                "else -> com.example.Status.Pending }"
    }

    @Test
    fun `the code is written with the names of Kotlin`() {
        val size: StorybookParameter =
            parameter("very odd", "enum", "Very big")
                .copy(
                    kotlin = "`very odd`",
                    options = listOf("Very big"),
                    written = listOf("Card.Size.`Very big`"),
                )
        val component: StorybookStory = story("com.example", size).copy(kotlin = "com.example.`in`")

        storyJs(component, "com", emptyList()) shouldContain
            """code("`in`", [{"name":"very odd","kotlin":"`very odd`","type":"enum",""" +
                """"entries":{"Very big":"Card.Size.`Very big`"},"cases":{}}])"""
    }

    @Test
    fun `a callback says what it changes`() {
        val component: StorybookStory =
            story(
                "com.example",
                parameter("checked", "boolean", "true"),
                parameter("onCheckedChange", "action").copy(changes = "checked"),
            )

        val expected = """{"onCheckedChange":"checked"}"""
        storyJs(component, "com", emptyList()) shouldContain
            """paint("com-example-Card", $expected)"""
        componentsJs(listOf(component), "com") shouldContain """"changes":$expected"""
    }

    @Test
    fun `the KDoc describes the component and its parameters`() {
        val component: StorybookStory =
            story("com.example", parameter("checked", "boolean", "true"))
                .copy(kdoc = Kdoc("A switch.", mapOf("checked" to "whether it is on")))

        val story: String = storyJs(component, "com", emptyList())

        story shouldContain """description: { component: "A switch." }"""
        story shouldContain """"description":"whether it is on""""
    }

    @Test
    fun `the files that are the same for every project are in the plugin`() {
        for (file in WEB_FILES) storybookFile("web/$file").isEmpty() shouldBe false
        for (file in PAINTER_FILES) storybookFile("painter/$file").isEmpty() shouldBe false
        painterHtml("orders.mjs") shouldContain """src="./orders.mjs""""
        StorybookDependencies.composeFoundation shouldContain "foundation:foundation:"
        StorybookDependencies.kotlinxBrowser shouldContain "kotlinx-browser:"
    }

    @Test
    fun `Storybook never asks for another port`() {
        storybookFile("npm/package.json") shouldContain "--exact-port"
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

    private val icon: StorybookParameter = parameter("icon", "icon")

    private val slot: StorybookParameter =
        parameter("content", "sample", sample = "{ Slot(\"content\") }").copy(isSlot = true)

    private fun case(name: String, vararg fields: StorybookParameter) =
        StorybookCase(
            name = name,
            kotlin = "com.example.Status.$name",
            written = "Status.$name",
            sample = "com.example.Status.$name",
            isPublic = true,
            fixed = emptyList(),
            fields = fields.toList(),
        )

    private fun story(packageName: String, vararg parameters: StorybookParameter) =
        StorybookStory(packageName, "Card", "", "", parameters.toList(), code = "")

    private fun parameter(
        name: String,
        type: String,
        value: String = "",
        enumClass: String = "",
        options: List<String> = emptyList(),
        arguments: Int = 0,
        sample: String = "",
    ) = StorybookParameter(name, type, value, enumClass, options, arguments, sample)
}
