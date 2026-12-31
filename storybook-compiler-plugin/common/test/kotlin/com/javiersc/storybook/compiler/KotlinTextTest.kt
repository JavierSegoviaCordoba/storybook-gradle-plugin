package com.javiersc.storybook.compiler

import kotlin.test.Test
import kotlin.test.assertEquals

class KotlinTextTest {

    @Test
    fun `a literal keeps what Kotlin would read as something else`() {
        assertEquals("\"Line 1\\u000aLine 2\"", "Line 1\nLine 2".kotlinLiteral())
        assertEquals("\"\\\"\\\$\\\\\"", "\"$\\".kotlinLiteral())
    }

    @Test
    fun `a text and its lines fit in JSON`() {
        assertEquals("\"a\\u000a\\\"b\\\"\"", "a\n\"b\"".json())
        assertEquals("""{"a":[1,2]}""", jsonObject("a" to jsonArray(listOf("1", "2"))))
    }
}
