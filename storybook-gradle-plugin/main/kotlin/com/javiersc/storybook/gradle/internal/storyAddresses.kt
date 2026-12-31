package com.javiersc.storybook.gradle.internal

/**
 * Checks that no two [stories] are the same function: Storybook writes a file for each one, and in
 * some systems the names of the files don't tell the capital letters.
 */
internal fun checkNames(stories: List<StorybookStory>) {
    val repeated: List<List<StorybookStory>> =
        stories.groupBy { it.urlKey.lowercase() }.values.filter { it.size > 1 }
    check(repeated.isEmpty()) {
        "Each story needs a function with a name of its own in its package, and these ones share " +
            "it: ${repeated.joinToString { same -> same.joinToString(" and ") { it.id } }}. " +
            "Rename one, or leave only one of them in Storybook."
    }
}

/**
 * Checks the ids that the [stories] ask for: Storybook would change what it doesn't accept, and the
 * links to the id that was asked for would open nothing.
 */
internal fun checkAddresses(stories: List<StorybookStory>) {
    val asked: List<StorybookStory> = stories.filter { it.address.isNotEmpty() }
    val wrong: List<StorybookStory> = asked.filterNot { Address.matches(it.address) }
    check(wrong.isEmpty()) {
        "An id has lowercase letters and digits, with single `-` between them, as `trip-card`: " +
            wrong.joinToString { "`${it.address}` of ${it.id}" }
    }
    val repeated: List<List<StorybookStory>> =
        asked.groupBy { it.address }.values.filter { it.size > 1 }
    check(repeated.isEmpty()) {
        "Each story needs an id of its own: " +
            repeated.joinToString { same ->
                "`${same.first().address}` is in ${same.joinToString(" and ") { it.id }}"
            }
    }
}

private val Address: Regex = Regex("""[\p{Ll}\p{Lo}\p{Nd}]+(-[\p{Ll}\p{Lo}\p{Nd}]+)*""")
