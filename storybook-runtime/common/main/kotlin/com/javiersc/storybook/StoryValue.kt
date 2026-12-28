package com.javiersc.storybook

/**
 * The value that the control of a parameter has when its story opens. Without it, its default of
 * Kotlin, and without that one, one of its type.
 *
 * @param value the value as text, as `"Porto"`, `"42"`, `"true"` or `"Paid"` of an enum. It is
 *   checked against the type of the parameter when it compiles.
 * @param from the name of a function without parameters of the same package that gives it, for what
 *   a text can't say, as a painter; for a content, a composable that draws it.
 */
@Target(AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class StoryValue(val value: String = "", val from: String = "")
