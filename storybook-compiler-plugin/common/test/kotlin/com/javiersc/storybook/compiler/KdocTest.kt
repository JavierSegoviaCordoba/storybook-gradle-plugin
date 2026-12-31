package com.javiersc.storybook.compiler

import kotlin.test.Test
import kotlin.test.assertEquals

class KdocTest {

    @Test
    fun `it describes the component and its parameters`() {
        val kdoc: Kdoc =
            kdocOf(
                """
                |/**
                | * A switch.
                | *
                | * Two states.
                | *
                | * @param checked whether it
                | *   is on
                | * @param [label] its text
                | * @return nothing
                | */
                """
                    .trimMargin()
            )

        assertEquals("A switch.\n\nTwo states.", kdoc.description)
        assertEquals(mapOf("checked" to "whether it is on", "label" to "its text"), kdoc.parameters)
    }

    @Test
    fun `one line is enough and its words are only words`() {
        assertEquals(
            Kdoc("A switch that is fun to use.", emptyMap()),
            kdocOf("/** A switch that is fun to use. */"),
        )
    }

    @Test
    fun `an annotation inside a block of code is not a tag`() {
        val kdoc: Kdoc = kdocOf("/**\n * As:\n * ```\n * @Composable\n * ```\n */")

        assertEquals("As:\n```\n@Composable\n```", kdoc.description)
    }

    @Test
    fun `without a comment there is nothing`() {
        assertEquals(Kdoc("", emptyMap()), kdocOf(""))
    }
}
