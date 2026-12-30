package com.javiersc.storybook.gradle.internal

internal val PAINTER_HEADER: String =
    """
    @file:OptIn(ExperimentalComposeUiApi::class, ExperimentalWasmJsInterop::class)

    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.layout.Box
    import androidx.compose.foundation.layout.defaultMinSize
    import androidx.compose.foundation.layout.fillMaxSize
    import androidx.compose.foundation.layout.padding
    import androidx.compose.foundation.background
    import androidx.compose.foundation.border
    import androidx.compose.foundation.Image as Picture
    import androidx.compose.foundation.layout.Row
    import androidx.compose.foundation.layout.fillMaxWidth
    import androidx.compose.foundation.layout.width
    import androidx.compose.foundation.layout.size
    import androidx.compose.foundation.text.BasicText
    import androidx.compose.foundation.lazy.items
    import androidx.compose.foundation.lazy.LazyColumn
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.text.TextStyle
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.runtime.Composable
    import androidx.compose.runtime.CompositionLocalProvider
    import androidx.compose.runtime.compositionLocalOf
    import androidx.compose.runtime.getValue
    import androidx.compose.runtime.mutableStateOf
    import androidx.compose.runtime.remember
    import androidx.compose.runtime.setValue
    import androidx.compose.ui.ExperimentalComposeUiApi
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.drawBehind
    import androidx.compose.ui.geometry.Rect
    import androidx.compose.ui.geometry.CornerRadius
    import androidx.compose.ui.geometry.Offset
    import androidx.compose.ui.geometry.Size
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.Path
    import androidx.compose.ui.graphics.PathEffect
    import androidx.compose.ui.graphics.SolidColor
    import androidx.compose.ui.graphics.StrokeCap
    import androidx.compose.ui.graphics.StrokeJoin
    import androidx.compose.ui.graphics.painter.ColorPainter
    import androidx.compose.ui.graphics.painter.BitmapPainter
    import androidx.compose.ui.graphics.drawscope.DrawScope
    import androidx.compose.ui.graphics.drawscope.Stroke
    import androidx.compose.ui.graphics.drawscope.withTransform
    import androidx.compose.ui.graphics.painter.Painter
    import androidx.compose.ui.graphics.vector.ImageVector
    import androidx.compose.ui.graphics.vector.PathParser
    import androidx.compose.ui.graphics.vector.path
    import androidx.compose.ui.graphics.toArgb
    import androidx.compose.ui.graphics.toComposeImageBitmap
    import androidx.compose.ui.graphics.vector.rememberVectorPainter
    import androidx.compose.ui.platform.LocalDensity
    import androidx.compose.ui.layout.onGloballyPositioned
    import androidx.compose.ui.layout.boundsInRoot
    import androidx.compose.ui.input.pointer.pointerHoverIcon
    import androidx.compose.ui.input.pointer.PointerIcon
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.Dp
    import androidx.compose.ui.window.ComposeViewport
    import kotlin.io.encoding.Base64
    import kotlin.js.ExperimentalWasmJsInterop
    import org.jetbrains.skia.Image
    import androidx.compose.runtime.LaunchedEffect
    import androidx.compose.runtime.key
    import androidx.compose.ui.geometry.isSpecified
    import androidx.compose.ui.graphics.Canvas
    import androidx.compose.ui.graphics.ImageBitmap
    import androidx.compose.ui.graphics.asSkiaBitmap
    import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
    import androidx.compose.ui.unit.Density
    import androidx.compose.ui.unit.LayoutDirection
    import org.jetbrains.skia.EncodedImageFormat
    import kotlinx.browser.document
    import kotlinx.browser.window
    import org.w3c.dom.MessageEvent

    private fun decode(text: String): String = js("decodeURIComponent(text)")

    private fun textOf(event: MessageEvent): String = js("String(event.data)")

    private fun tell(message: String): Unit = js("window.parent.postMessage(message, location.origin)")

    private fun encode(text: String): String = js("encodeURIComponent(text)")

    /**
     * The background and the grid chosen in Storybook: the canvas is opaque, so what Storybook paints
     * behind it would not be seen.
     */
    private fun Modifier.backdrop(values: Map<String, String>): Modifier =
        fillMaxSize().drawBehind {
            val chosen: String? = values["storybook.background"]?.removePrefix("#")
            if (chosen != null) drawRect(Color(0xFF000000 or chosen.toLong(16)))
            if (values["storybook.grid"] != "true") return@drawBehind
            val cell: Float = 20.dp.toPx()
            fun line(index: Int): Color = Color(0x80808080).copy(alpha = if (index % 5 == 0) 0.5f else 0.2f)
            for (index in 0..(size.width / cell).toInt()) {
                drawLine(line(index), Offset(index * cell, 0f), Offset(index * cell, size.height))
            }
            for (index in 0..(size.height / cell).toInt()) {
                drawLine(line(index), Offset(0f, index * cell), Offset(size.width, index * cell))
            }
        }

    /** A callback of the component, with what it received. */
    private fun act(name: String, vararg values: Any?) {
        tell("action:" + name + values.joinToString("") { "&" + encode(it.toString()) })
    }

    /** [name] with the path of the slot that its component is in. */
    private fun Map<String, String>.told(name: String): String =
        get("storybook.path").orEmpty() + name

    /** Stands for the content that the component receives. */
    @Composable
    private fun Slot(name: String) {
        when (val chosen: String = LocalValues.current[name].orEmpty()) {
            "" -> Placeholder(LocalValues.current.told(name))
            "-" -> Unit
            // With its own defaults, not with what was chosen for the component around it
            else ->
                LocalValues.current.inside(name).let { values ->
                    CompositionLocalProvider(LocalValues provides values) {
                        Story(chosen.replace('-', '.'), values)
                    }
                }
        }
    }

    /** The values of what is in the slot [name], whose path its callbacks are told with. */
    private fun Map<String, String>.inside(name: String): Map<String, String> {
        val prefix = "" + name + "-"
        val own: Map<String, String> =
            filterKeys { it.startsWith(prefix) }.mapKeys { it.key.removePrefix(prefix) }
        return own + ("storybook.path" to told(prefix))
    }

    private val LocalValues = compositionLocalOf<Map<String, String>> { emptyMap() }

    /**
     * The icon `image` of Lucide (https://lucide.dev, ISC license) in the middle, when there is room.
     * Its drawing is of 24 by 24.
     */
    private fun DrawScope.pictureIcon(color: Color) {
        val side: Float = 24.dp.toPx()
        if (size.height < side) return
        val stroke = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        withTransform({
            translate(center.x - side / 2, center.y - side / 2)
            scale(side / 24f, side / 24f, pivot = Offset.Zero)
        }) {
            drawRoundRect(color, Offset(3f, 3f), Size(18f, 18f), CornerRadius(2f), style = stroke)
            drawCircle(color, radius = 2f, center = Offset(9f, 9f), style = stroke)
            drawPath(mountain, color, style = stroke)
        }
    }

    // Lazy: a `Path` can't be created before the drawing engine is loaded
    private val mountain: Path by lazy {
        PathParser().parsePathString("m21 15-3.086-3.086a2 2 0 0 0-2.828 0L6 21").toPath()
    }

    @Composable
    private fun Placeholder(path: String) {
        // A mid grey is read on a light theme and on a dark one
        val grey = Color(0xFF8A8A8A)
        var bounds: Rect by remember { mutableStateOf(Rect.Zero) }
        val density: Float = LocalDensity.current.density
        Box(
            Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                .onGloballyPositioned { bounds = it.boundsInRoot() }
                .pointerHoverIcon(PointerIcon.Hand)
                // Its corner in the pixels of the page, where the menu opens
                .clickable { tell("slot:${'$'}path&${'$'}{bounds.right / density}&${'$'}{bounds.bottom / density}") }
                .drawBehind {
                val width: Float = 1.5.dp.toPx()
                val dashes = floatArrayOf(5.dp.toPx(), 4.dp.toPx())
                drawRoundRect(
                    grey,
                    cornerRadius = CornerRadius(8.dp.toPx()),
                    style = Stroke(width, pathEffect = PathEffect.dashPathEffect(dashes)),
                )
                pictureIcon(grey)
            }
        )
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
        ComposeViewport(document.body!!) {
            if (id == "icons" || id == "images") {
                Themed(values) { Assets(id) }
                return@ComposeViewport
            }
            // The canvas fills the area, so this is the room of the `padded` layout of Storybook,
            // and what comes out of a component, as its shadow, is still drawn
            Themed(values) {
                Box(Modifier.backdrop(values).padding(if (id in screens) 0.dp else 16.dp)) {
                    CompositionLocalProvider(LocalValues provides values) { Story(id, values) }
                }
            }
        }
        tell("ready")
    }
    """
        .trimIndent()
