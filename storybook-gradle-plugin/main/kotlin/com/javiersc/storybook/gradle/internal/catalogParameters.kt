package com.javiersc.storybook.gradle.internal

/**
 * The parameter that this entry has. The cases of a sealed type are the ones of [sealed], as only
 * the file that declares it knows them whole.
 */
internal fun CatalogEntry.parameter(sealed: Map<String, List<StorybookCase>>): StorybookParameter {
    val parameter =
        StorybookParameter(
            name = text("name"),
            kotlin = text("kotlin"),
            type = text("type"),
            value = text("value"),
            enumClass = text("enum"),
            options = texts("options"),
            arguments = number("arguments"),
            sample = text("sample"),
            changes = text("changes"),
            nullable = flag("nullable"),
            isSlot = flag("slot"),
            written = texts("written"),
        )
    if (parameter.type != "sealed") return parameter
    // The type of a library without the plugin has only what its users see of it
    val cases: List<StorybookCase> =
        sealed[parameter.enumClass] ?: entries("cases").map { it.case() }.filter { it.isPublic }
    check(cases.isNotEmpty()) {
        "No case of `${parameter.enumClass}` can be written by Storybook for the parameter " +
            "`${parameter.name}`: make one public, or give the parameter a default value."
    }
    val options: List<String> = cases.map { it.name }
    val value: String = parameter.value.takeIf { it in options } ?: options.first()
    return parameter.copy(options = options, value = value, cases = cases)
}

internal fun CatalogEntry.case(): StorybookCase =
    StorybookCase(
        name = text("name"),
        kotlin = text("kotlin"),
        written = text("written"),
        sample = text("sample"),
        isPublic = flag("public"),
        fixed = texts("fixed"),
        fields =
            entries("fields").map { field ->
                StorybookParameter(
                    name = field.text("name"),
                    kotlin = field.text("kotlin"),
                    type = field.text("type"),
                    value = field.text("value"),
                    enumClass = field.text("enum"),
                    options = field.texts("options"),
                    written = field.texts("written"),
                )
            },
    )
