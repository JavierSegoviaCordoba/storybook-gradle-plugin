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
        val all = if (kind == "icons") icons else images
        val found = all.filter { it.second.contains(search, ignoreCase = true) }
        // How many times the code passes each one to this parameter, as `key*times,key*times`
        val used: Map<String, Int> =
            values["used"].orEmpty().split(",").filter { "*" in it }.associate {
                it.substringBeforeLast("*") to it.substringAfterLast("*").toInt()
            }
        val inUse = found.filter { it.first in used }.sortedByDescending { used.getValue(it.first) }
        LazyColumn(Modifier.fillMaxSize().background(Color.White)) {
            if (inUse.isNotEmpty()) {
                item { Section("In use") }
                items(inUse) { (key, name, drawn) ->
                    Asset(kind, key, name, drawn, values, times = used[key])
                }
                item { Section("All") }
            }
            items(found) { (key, name, drawn) -> Asset(kind, key, name, drawn, values) }
        }
    }

    @Composable
    private fun Section(title: String) {
        BasicText(
            title,
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            TextStyle(fontWeight = FontWeight.Bold),
        )
    }

    @Composable
    private fun Asset(
        kind: String,
        key: String,
        name: String,
        drawn: @Composable () -> Any,
        values: Map<String, String>,
        times: Int? = null,
    ) {
        val chosen: Color = if (values["chosen"] == key) Color(0x33029CFD) else Color.Transparent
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
            BasicText(name, Modifier.padding(start = 10.dp).weight(1f))
            if (times != null) BasicText(times.toString(), style = TextStyle(color = Color.Gray))
        }
    }
    """
        .trimIndent()
