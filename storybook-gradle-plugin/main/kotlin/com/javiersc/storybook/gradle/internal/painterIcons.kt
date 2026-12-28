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

    @Composable
    private fun Assets(kind: String, values: Map<String, String>) {
        val search: String = values["q"].orEmpty()
        val found =
            (if (kind == "icons") icons else images).filter {
                it.second.contains(search, ignoreCase = true)
            }
        LazyColumn(Modifier.fillMaxSize().background(Color.White)) {
            items(found) { (key, name, drawn) ->
                val chosen: Color =
                    if (values["chosen"] == key) Color(0x33029CFD) else Color.Transparent
                Row(
                    Modifier.fillMaxWidth()
                        .background(chosen)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable { tell("asset:" + key) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val asset: Any = drawn()
                    val painter: Painter =
                        if (asset is ImageVector) rememberVectorPainter(asset) else asset as Painter
                    Picture(painter, null, Modifier.size(if (kind == "icons") 20.dp else 56.dp))
                    BasicText(name, Modifier.padding(start = 10.dp))
                }
            }
        }
    }
    """
        .trimIndent()
