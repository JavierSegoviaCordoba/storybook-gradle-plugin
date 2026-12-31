package com.javiersc.storybook.gradle.internal

import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlin.test.Test

class StorybookAddressesTest {

    @Test
    fun `a story has the id that it asks for, and else the one of Storybook`() {
        val card: StorybookStory = story("TripCard", address = "trip-card")

        storyJs(card, "com", listOf(card)) shouldContain
            "  title: \"Components/Cards/TripCard\",\n  id: 'trip-card',\n  tags:"
        val without: StorybookStory = card.copy(address = "")
        storyJs(without, "com", listOf(without)) shouldNotContain "\n  id:"
    }

    @Test
    fun `an id that Storybook would change is an error`() {
        for (address in listOf("Trip-Card", "trip card", "trip--card", "-trip", "trip.card")) {
            shouldThrow<IllegalStateException> {
                    checkAddresses(listOf(story("TripCard", address)))
                }
                .message
                .orEmpty() shouldContain "`$address` of com.example.TripCard"
        }
        shouldNotThrowAny { checkAddresses(listOf(story("Día", "día-2"), story("Tag"))) }
    }

    @Test
    fun `two stories with the same id are an error`() {
        shouldThrow<IllegalStateException> {
                checkAddresses(listOf(story("Card", "card"), story("Tile", "card")))
            }
            .message shouldBe
            "Each story needs an id of its own: `card` is in com.example.Card and com.example.Tile"
    }

    @Test
    fun `two functions with the same name are an error that says both`() {
        val message: String =
            shouldThrow<IllegalStateException> {
                    checkNames(listOf(story("Card"), story("Tile"), story("Card"), story("tile")))
                }
                .message
                .orEmpty()

        message shouldContain "com.example.Card and com.example.Card"
        message shouldContain "com.example.Tile and com.example.tile"
        shouldNotThrowAny { checkNames(listOf(story("Card"), story("Tile"))) }
    }

    private fun story(function: String, address: String = "") =
        StorybookStory(
            packageName = "com.example",
            function = function,
            group = "Cards",
            name = "",
            parameters = emptyList(),
            code = "",
            address = address,
        )
}
