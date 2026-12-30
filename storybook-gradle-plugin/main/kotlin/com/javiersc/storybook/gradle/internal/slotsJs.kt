package com.javiersc.storybook.gradle.internal

import groovy.json.JsonOutput

/** Every component that can stand in a slot, by the folder it has in the sidebar. */
internal fun componentsJs(stories: List<StorybookStory>, prefix: String): String {
    val components: List<Map<String, Any>> =
        stories
            .filterNot { it.isScreen }
            .sortedWith(compareBy({ it.folder(prefix) }, { it.shownName }))
            .map { story ->
                mapOf(
                    "key" to story.urlKey,
                    "id" to story.id,
                    "name" to story.shownName,
                    "group" to story.folder(prefix),
                    "controls" to
                        story.parameters.mapNotNull { parameter ->
                            val used: Map<String, Int>? = story.assetUses[parameter.name]
                            control(parameter)?.let {
                                if (used == null) it else it + ("used" to used)
                            }
                        },
                )
            }
    return "export const COMPONENTS = ${JsonOutput.toJson(components)};\n"
}

internal fun assetsJs(assets: List<StorybookAsset>): String =
    "export const ASSETS = " +
        JsonOutput.toJson(
            assets.map { mapOf("key" to it.key, "name" to it.name, "type" to it.type) }
        ) +
        ";\n"

/** How [parameter] is set inside a slot, or null when there is nothing to choose. */
private fun control(parameter: StorybookParameter): Map<String, Any>? {
    val options: List<List<String>> =
        when {
            parameter.type == "enum" || parameter.type == "sealed" ->
                parameter.options.map { listOf(it, it) }
            parameter.type == "sample" && parameter.nullable && !parameter.isSlot ->
                listOf(listOf("", "(sample)"), listOf("-", "(none)"))
            else -> emptyList()
        }
    val type: String =
        when {
            parameter.isSlot -> "slot"
            parameter.type == "string?" -> "string"
            else -> parameter.type
        }
    val shown: Boolean = type != "action" && (type != "sample" || options.isNotEmpty())
    val control: Map<String, Any> =
        mapOf(
            "name" to parameter.name,
            "type" to type,
            "value" to parameter.value,
            "nullable" to parameter.nullable,
        )
    if (!shown) return null
    val cases: Map<String, Any> =
        parameter.cases.associate { case -> case.name to case.fields.mapNotNull(::control) }
    val complete: Map<String, Any> = control + ("cases" to cases)
    return if (options.isEmpty()) complete else complete + ("options" to options)
}

/**
 * The panel `Slots`: a list cannot show groups nor pictures, so what goes in each slot is chosen
 * here, by folders, searching, and seeing each component on passing over it.
 */
internal val SLOTS_JS: String =
    """
    import React, { useState } from 'react';
    import { useArgs, useParameter } from 'storybook/manager-api';
    import { COMPONENTS } from './components.js';
    import { Parameters } from './parameters.js';
    import { Picker, Preview, choose } from './picker.js';
    import { IconPicker } from './icons.js';

    const h = React.createElement;
    const line = '1px solid rgba(128, 128, 128, 0.25)';

    export const Slots = () => {
      const slots = useParameter('slots', []);
      const [args, updateArgs] = useArgs();
      const [slot, setSlot] = useState();
      const [over, setOver] = useState();
      if (slots.length === 0) return h('p', { style: { padding: 16 } }, 'This component has no slots, icons or images.');

      const current = slots.find((it) => it.name === slot) ?? slots[0];
      return h('div', { style: { display: 'flex', height: '100%' } },
        h('div', { style: { width: 120, borderRight: line } }, slots.map((it) =>
          h('button', {
            key: it.name,
            type: 'button',
            onClick: () => setSlot(it.name),
            style: {
              display: 'block', width: '100%', textAlign: 'left', padding: '8px 12px', border: 0,
              cursor: 'pointer', color: 'inherit', background: 'transparent',
              fontWeight: it.name === current.name ? 700 : 400,
            },
          }, it.name))),
        h('div', { style: { width: 260, overflow: 'auto', borderRight: line } },
          current.asset ? h(IconPicker, {
            kind: current.asset,
            chosen: args[current.name] ?? '',
            nullable: current.nullable,
            used: current.used,
            onChoose: (key) => choose(args, updateArgs, current.name, key),
          }) : h(Picker, {
            chosen: args[current.name] ?? '',
            nullable: current.nullable,
            onChoose: (key) => choose(args, updateArgs, current.name, key),
            onOver: setOver,
          })),
        h('div', { style: { width: 420, overflow: 'auto', borderRight: line, padding: 8 } },
          h(Parameters, {
            component: args[current.name], path: current.name, args, updateArgs,
          })),
        h('div', { style: { flex: 1, padding: 12 } }, h(Preview, { component: over })));
    };
    """
        .trimIndent()
