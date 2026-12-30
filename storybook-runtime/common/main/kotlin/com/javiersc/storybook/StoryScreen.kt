package com.javiersc.storybook

/**
 * Puts a whole screen in Storybook, filling its canvas. Screens are only shown with `storybook {
 * screens(true) }`, and are not offered for the slots of components.
 *
 * @param group its folder in Storybook, as `Screens/Account`; the one of its package without it.
 * @param name its name in Storybook; the one of the function without it.
 * @param id its id in the address, `?path=/story/<id>--story`, as `trip-card`: it stays the same
 *   when its folder or its name change. Storybook makes it of both without it.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class StoryScreen(
    val group: String = "",
    val name: String = "",
    val id: String = "",
)
