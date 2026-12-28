package com.javiersc.storybook.gradle.internal

/** The list of the icons with their drawings, which the menu of Storybook shows. */
internal val PAINTER_ICONS: String =
    """
    private fun icon(key: String?): ImageVector =
        icons.firstOrNull { it.first == key }?.third?.invoke() ?: sampleIcon

    @Composable
    private fun Icons(values: Map<String, String>) {
        val search: String = values["q"].orEmpty()
        val found = icons.filter { it.second.contains(search, ignoreCase = true) }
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
                    Image(rememberVectorPainter(drawn()), null, Modifier.size(20.dp))
                    BasicText(name, Modifier.padding(start = 10.dp))
                }
            }
        }
    }
    """
        .trimIndent()
