package com.javiersc.storybook.gradle.internal

import groovy.json.JsonOutput

/** Every component that can stand in a slot, by the folder it has in the sidebar. */
internal fun componentsJs(stories: List<StorybookStory>, prefix: String): String {
    val components: List<Map<String, String>> =
        stories
            .map {
                mapOf("key" to it.urlKey, "id" to it.id, "name" to it.shownName) +
                    ("group" to it.folder(prefix))
            }
            .sortedWith(compareBy({ it["group"] }, { it["name"] }))
    return "export const COMPONENTS = ${JsonOutput.toJson(components)};\n"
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

    const h = React.createElement;
    const line = '1px solid rgba(128, 128, 128, 0.25)';

    export const Slots = () => {
      const slots = useParameter('slots', []);
      const [args, updateArgs] = useArgs();
      const [slot, setSlot] = useState();
      const [search, setSearch] = useState('');
      const [over, setOver] = useState();
      if (slots.length === 0) return h('p', { style: { padding: 16 } }, 'This component has no slots.');

      const current = slots.find((it) => it.name === slot) ?? slots[0];
      const found = COMPONENTS.filter((it) =>
        `${'$'}{it.group} ${'$'}{it.name}`.toLowerCase().includes(search.toLowerCase()));
      const groups = [...new Set(found.map((it) => it.group))];
      const row = (key, label, component) => h('button', {
        key,
        type: 'button',
        onClick: () => updateArgs({ [current.name]: key }),
        onMouseEnter: () => setOver(component),
        style: {
          display: 'block', width: '100%', textAlign: 'left', padding: '4px 24px', border: 0,
          cursor: 'pointer', color: 'inherit',
          background: (args[current.name] ?? '') === key ? 'rgba(2, 156, 253, 0.2)' : 'transparent',
        },
      }, label);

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
          h('input', {
            placeholder: 'Search',
            value: search,
            onChange: (event) => setSearch(event.target.value),
            style: { width: 'calc(100% - 24px)', margin: 12, padding: 6 },
          }),
          row('', '(sample)'),
          current.nullable && row('-', '(none)'),
          groups.map((group) => h('div', { key: group },
            h('div', { style: { padding: '8px 12px', fontWeight: 700 } }, group || 'Components'),
            found.filter((it) => it.group === group).map((it) => row(it.key, it.name, it))))),
        h('div', { style: { flex: 1, padding: 12 } },
          over && h('iframe', {
            key: over.id,
            title: over.name,
            src: `painter/index.html?id=${'$'}{encodeURIComponent(over.id)}`,
            style: { width: '100%', height: '100%', border: line },
          })));
    };
    """
        .trimIndent()
