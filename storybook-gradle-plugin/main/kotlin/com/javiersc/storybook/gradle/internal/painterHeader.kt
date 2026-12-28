package com.javiersc.storybook.gradle.internal

internal val PAINTER_HEADER: String =
    """
    @file:OptIn(ExperimentalComposeUiApi::class, ExperimentalWasmJsInterop::class)

    import androidx.compose.foundation.background
    import androidx.compose.foundation.layout.padding
    import androidx.compose.foundation.text.BasicText
    import androidx.compose.runtime.Composable
    import androidx.compose.runtime.getValue
    import androidx.compose.runtime.mutableStateOf
    import androidx.compose.runtime.setValue
    import androidx.compose.ui.ExperimentalComposeUiApi
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.SolidColor
    import androidx.compose.ui.graphics.painter.ColorPainter
    import androidx.compose.ui.graphics.painter.Painter
    import androidx.compose.ui.graphics.vector.ImageVector
    import androidx.compose.ui.graphics.vector.path
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.window.ComposeViewport
    import kotlin.js.ExperimentalWasmJsInterop
    import kotlinx.browser.document
    import kotlinx.browser.window
    import org.w3c.dom.MessageEvent

    private fun decode(text: String): String = js("decodeURIComponent(text)")

    private fun textOf(event: MessageEvent): String = js("String(event.data)")

    private fun tell(message: String): Unit = js("window.parent.postMessage(message, location.origin)")

    /** Stands for the content that the component receives. */
    @Composable
    private fun Slot(name: String) {
        BasicText(name, Modifier.background(Color(0x22808080)).padding(12.dp))
    }

    private val sampleIcon: ImageVector =
        ImageVector.Builder(
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            )
            .apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(12f, 2f)
                    lineTo(22f, 12f)
                    lineTo(12f, 22f)
                    lineTo(2f, 12f)
                    close()
                }
            }
            .build()

    private val samplePicture: Painter = ColorPainter(Color(0xFF94A3B8))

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
        ComposeViewport(document.body!!) { Themed(values) { Story(id, values) } }
        tell("ready")
    }
    """
        .trimIndent()
