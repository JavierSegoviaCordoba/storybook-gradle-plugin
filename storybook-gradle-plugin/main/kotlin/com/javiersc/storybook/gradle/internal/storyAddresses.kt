package com.javiersc.storybook.gradle.internal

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
