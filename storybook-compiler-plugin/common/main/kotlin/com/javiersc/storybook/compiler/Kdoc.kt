package com.javiersc.storybook.compiler

/** What the KDoc of a component says: about itself, and about each of its `@param`. */
internal data class Kdoc(val description: String, val parameters: Map<String, String>) {

    fun json(): String =
        jsonObject(
            "description" to description.json(),
            "parameters" to jsonObject(parameters.mapValues { it.value.json() }),
        )
}

/**
 * Reads [comment], a whole KDoc with its marks, by its lines, as KDoc is defined: a line that
 * starts with `@` and is not of a block of code opens a tag, which lasts until the next one.
 */
internal fun kdocOf(comment: String): Kdoc {
    val content: String = comment.trim().removePrefix("/**").removeSuffix("*/")
    val blocks: MutableList<MutableList<String>> = mutableListOf(mutableListOf())
    var isCode = false
    for (line in content.lines().map(::withoutAsterisk)) {
        if (line.trimStart().startsWith(FENCE)) isCode = !isCode
        if (line.trimStart().startsWith("@") && !isCode) blocks += mutableListOf<String>()
        blocks.last() += line
    }
    return Kdoc(
        description = blocks.first().joinToString("\n").trim(),
        parameters = blocks.drop(1).mapNotNull(::parameter).toMap(),
    )
}

private fun withoutAsterisk(line: String): String {
    val trimmed: String = line.trimStart()
    return if (trimmed.startsWith("*")) trimmed.drop(1).removePrefix(" ").trimEnd() else line.trim()
}

/** The name and the text of a `@param`, or null when [block] is another tag. */
private fun parameter(block: List<String>): Pair<String, String>? {
    val words: List<String> = block.flatMap { it.split(' ', '\t') }.filter { it.isNotEmpty() }
    if (words.first() != "@param" || words.size < 2) return null
    return words[1].removeSurrounding("[", "]") to words.drop(2).joinToString(" ")
}

private const val FENCE = "```"
