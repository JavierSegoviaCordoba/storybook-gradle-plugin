package com.javiersc.storybook

/**
 * Puts a component in Storybook, with a control for each of its parameters.
 *
 * @param group its folder in Storybook, as `Inputs/Button`; the one of its package without it.
 * @param name its name in Storybook; the one of the function without it.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class StoryComponent(val group: String = "", val name: String = "")
