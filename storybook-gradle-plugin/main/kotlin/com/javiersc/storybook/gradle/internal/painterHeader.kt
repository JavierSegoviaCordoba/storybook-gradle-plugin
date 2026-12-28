package com.javiersc.storybook.gradle.internal

internal val PAINTER_HEADER: String =
    """
    @file:OptIn(ExperimentalComposeUiApi::class, ExperimentalWasmJsInterop::class)

    import androidx.compose.runtime.Composable
    import androidx.compose.runtime.getValue
    import androidx.compose.runtime.mutableStateOf
    import androidx.compose.runtime.setValue
    import androidx.compose.ui.ExperimentalComposeUiApi
    import androidx.compose.ui.window.ComposeViewport
    import kotlin.js.ExperimentalWasmJsInterop
    import kotlinx.browser.document
    import kotlinx.browser.window
    import org.w3c.dom.MessageEvent

    private fun decode(text: String): String = js("decodeURIComponent(text)")

    private fun textOf(event: MessageEvent): String = js("String(event.data)")

    private fun tell(message: String): Unit = js("window.parent.postMessage(message, location.origin)")

    fun main() {
        val id: String = decode(window.location.search.removePrefix("?id="))
        var values: Map<String, String> by mutableStateOf(emptyMap())
        window.addEventListener("message") { event ->
            val message = event as MessageEvent
            if (message.origin == window.location.origin) {
                values =
                    textOf(message).split("&").filter { "=" in it }.associate {
                        decode(it.substringBefore("=")) to decode(it.substringAfter("="))
                    }
            }
        }
        ComposeViewport(document.body!!) { Story(id, values) }
        tell("ready")
    }
    """
        .trimIndent()
