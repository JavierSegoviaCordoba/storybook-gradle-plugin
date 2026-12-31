package com.javiersc.storybook.painter

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.io.encoding.Base64
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

/** An icon or an image of the project, drawn by reading it, as it can't be done before. */
internal class Asset<T : Any>(
    val key: String,
    val name: String,
    val read: @Composable () -> T,
)

@Composable
internal fun icon(key: String?): ImageVector =
    icons.firstOrNull { it.key == key }?.read?.invoke() ?: sampleIcon

/** An image of the project, or the one uploaded, which comes as `data:…;base64,…`. */
@Composable
internal fun picture(key: String?): Painter {
    if (key?.startsWith("data:") == true) {
        return remember(key) {
            val bytes: ByteArray = Base64.decode(key.substringAfter(","))
            BitmapPainter(Image.makeFromEncoded(bytes).toComposeImageBitmap())
        }
    }
    return images.firstOrNull { it.key == key }?.read?.invoke() ?: samplePicture
}

/** Draws every one of [assets], out of sight, and gives Storybook their pictures. */
@Composable
internal fun Assets(assets: List<Asset<*>>, side: Float) {
    val density: Density = LocalDensity.current
    val drawings: List<Result<String>> =
        assets.map { asset ->
            key(asset.key) {
                val painter: Painter = painterOf(asset.read())
                // An image of the resources has its size only once it is loaded
                remember(painter, painter.intrinsicSize) {
                    // One that can't be drawn doesn't leave the others out
                    runCatching { painter.png(side, density) }
                }
            }
        }
    LaunchedEffect(drawings) {
        val drawn: List<Pair<String, String>> =
            assets.zip(drawings).mapNotNull { (asset, drawing) ->
                drawing.getOrNull()?.let { asset.key to it }
            }
        val failed: List<String> =
            assets.zip(drawings).filter { it.second.isFailure }.map { it.first.name }
        tellAssets(drawn.map { it.first }, drawn.map { it.second }, failed)
    }
}

@Composable
private fun painterOf(asset: Any): Painter =
    when (asset) {
        is ImageVector -> rememberVectorPainter(asset)
        is Painter -> asset
        else -> error("${asset::class.simpleName} is neither an icon nor an image")
    }

/** Its drawing as a `data:` URL, with [side] as its longest one. */
private fun Painter.png(side: Float, density: Density): String {
    val natural: Size = intrinsicSize
    val isSized: Boolean = natural.isSpecified && natural.width > 0 && natural.height > 0
    val size: Size =
        if (isSized) natural * (side / maxOf(natural.width, natural.height))
        else Size(side, side)
    val bitmap = ImageBitmap(maxOf(1, size.width.toInt()), maxOf(1, size.height.toInt()))
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(bitmap), size) {
        with(this@png) { draw(size) }
    }
    val png = Image.makeFromBitmap(bitmap.asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)
    return "data:image/png;base64," + Base64.encode(checkNotNull(png).bytes)
}
