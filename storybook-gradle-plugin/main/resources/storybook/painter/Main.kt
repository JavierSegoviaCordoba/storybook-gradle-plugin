package com.javiersc.storybook.painter

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeViewport
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.MessageEvent

/** Draws the story of the address with the values that Storybook sends. */
fun main() {
    val id: String = decode(window.location.search.removePrefix("?id="))
    var values: Map<String, String> by mutableStateOf(emptyMap())
    window.addEventListener("message") { event ->
        val message = event as MessageEvent
        if (message.origin == window.location.origin) values = valuesOf(textOf(message))
    }
    ComposeViewport(checkNotNull(document.body)) {
        when (id) {
            "icons" -> Themed(values) { Assets(icons, side = 48f) }
            "images" -> Themed(values) { Assets(images, side = 112f) }
            // The canvas fills the area, so this is the room of the `padded` layout of Storybook,
            // and what comes out of a component, as its shadow, is still drawn
            else ->
                Themed(values) {
                    Box(Modifier.backdrop(values).padding(if (id in screens) 0.dp else 16.dp)) {
                        CompositionLocalProvider(LocalValues provides values) { Story(id, values) }
                    }
                }
        }
    }
    tellReady()
}

/** What Storybook sends, as `name=value&name=value`. */
private fun valuesOf(text: String): Map<String, String> =
    text
        .split("&")
        .filter { "=" in it }
        .associate { decode(it.substringBefore("=")) to decode(it.substringAfter("=")) }
