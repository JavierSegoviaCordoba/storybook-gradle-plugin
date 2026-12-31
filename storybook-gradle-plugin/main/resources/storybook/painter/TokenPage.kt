package com.javiersc.storybook.painter

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The page of a group of tokens: each one by its name, drawn as what it is. */
@Composable
internal fun TokenPage(tokens: List<Pair<String, Any>>) {
    LazyColumn(Modifier.fillMaxSize().background(Color.White)) {
        items(tokens) { (name, value) ->
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(name, Modifier.width(240.dp))
                when (value) {
                    is Color -> {
                        val edge = Modifier.size(56.dp, 32.dp).border(1.dp, Color.LightGray)
                        Box(edge.background(value))
                        BasicText(hex(value), Modifier.padding(start = 12.dp))
                    }
                    is Dp -> {
                        Box(Modifier.size(value, 16.dp).background(Color(0xFF93C5FD)))
                        BasicText(value.value.toString() + " dp", Modifier.padding(start = 12.dp))
                    }
                    is TextStyle ->
                        BasicText("John Doe 123", style = value.copy(color = Color.Black))
                }
            }
        }
    }
}

private fun hex(color: Color): String =
    "#" + color.toArgb().toUInt().toString(16).padStart(8, '0').uppercase()
