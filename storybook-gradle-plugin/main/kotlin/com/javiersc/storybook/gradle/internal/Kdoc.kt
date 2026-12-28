package com.javiersc.storybook.gradle.internal

/** What the KDoc of a component says: about itself, and about each of its `@param`. */
internal data class Kdoc(val description: String, val parameters: Map<String, String>)

internal fun kdocOf(code: String): Kdoc {
    val comment: String = KDOC.find(code.substringBefore("fun "))?.groupValues?.get(1).orEmpty()
    val lines: List<String> = comment.lines().map { it.trim().removePrefix("*").removePrefix(" ") }
    val description: String = lines.takeWhile { !it.startsWith("@") }.joinToString("\n").trim()
    val parameters: Map<String, String> =
        lines
            .dropWhile { !it.startsWith("@") }
            .joinToString("\n")
            .split(TAG)
            .mapNotNull { PARAMETER.find(it.trim()) }
            .associate { match ->
                val (name, text) = match.destructured
                name to text.replace(SPACES, " ").trim()
            }
    return Kdoc(description, parameters)
}

private val KDOC = Regex("""/\*\*(.*?)\*/""", RegexOption.DOT_MATCHES_ALL)
private val TAG = Regex("""(?m)^(?=@)""")
private val PARAMETER = Regex("""^@param\s+\[?(\w+)]?\s+(.*)$""", RegexOption.DOT_MATCHES_ALL)
private val SPACES = Regex("""\s+""")
