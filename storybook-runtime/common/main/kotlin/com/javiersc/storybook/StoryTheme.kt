package com.javiersc.storybook

/**
 * The theme around the components in Storybook: a composable whose last parameter is the content,
 * and whose other parameters, as a light or dark mode, are chosen in the top bar.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class StoryTheme
