package com.javiersc.storybook.gradle.internal

/** The list of the icons with their drawings, which the menu of Storybook shows. */
internal val PAINTER_ICONS: String =
    """
    @Composable
    private fun icon(key: String?): ImageVector =
        icons.firstOrNull { it.first == key }?.third?.invoke() ?: sampleIcon

    /** An image of the project, or the one uploaded, which comes as `data:…;base64,…`. */
    @Composable
    private fun picture(key: String?): Painter {
        if (key?.startsWith("data:") == true) {
            return remember(key) {
                val bytes: ByteArray = Base64.decode(key.substringAfter(","))
                BitmapPainter(Image.makeFromEncoded(bytes).toComposeImageBitmap())
            }
        }
        return images.firstOrNull { it.first == key }?.third?.invoke() ?: samplePicture
    }

    /** Draws every icon or image and gives Storybook their pictures, which it lists. */
    @Composable
    private fun Assets(kind: String) {
        val side: Float = if (kind == "icons") 48f else 112f
        val density = LocalDensity.current
        val pictures: List<String> =
            (if (kind == "icons") icons else images).map { (assetKey, _, drawn) ->
                key(assetKey) {
                    val asset: Any = drawn()
                    val painter: Painter =
                        if (asset is ImageVector) rememberVectorPainter(asset) else asset as Painter
                    // An image of the resources has its size only once it is loaded
                    remember(painter, painter.intrinsicSize) {
                        assetKey + "*" + painter.png(side, density)
                    }
                }
            }
        val message: String = "assets:" + pictures.joinToString(" ")
        LaunchedEffect(message) { tell(message) }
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
    """
        .trimIndent()
