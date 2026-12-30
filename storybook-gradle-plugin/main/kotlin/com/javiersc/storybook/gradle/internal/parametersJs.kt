package com.javiersc.storybook.gradle.internal

/**
 * The parameters of the component chosen in a slot, under its path (`edit-label`). A slot of it
 * only opens when a component is chosen for it, so a component can hold itself without an endless
 * loop.
 */
internal val PARAMETERS_JS: String =
    """
    import React, { useEffect, useRef } from 'react';
    import { COMPONENTS } from './components.js';
    import { choose } from './picker.js';
    import { IconButton } from './icons.js';

    const h = React.createElement;
    const field = { padding: 4, width: 220 };

    const input = (control, value, change) => {
      if (control.type === 'boolean') {
        return h('input', {
          type: 'checkbox',
          checked: String(value) === 'true',
          onChange: (event) => change(event.target.checked),
        });
      }
      if (control.options) {
        return h('select', { value, style: field, onChange: (event) => change(event.target.value) },
          control.options.map(([key, label]) => h('option', { key, value: key }, label)));
      }
      return h(Typed, { type: control.type === 'string' ? 'text' : 'number', value, change });
    };

    // It keeps what is typed: the args come back later, and would undo the last letters
    const Typed = ({ type, value, change }) => {
      const element = useRef();
      useEffect(() => {
        if (document.activeElement !== element.current) element.current.value = value;
      }, [value]);
      return h('input', {
        ref: element,
        type,
        defaultValue: value,
        style: field,
        onChange: (event) => change(event.target.value),
      });
    };

    export const Parameters = ({ component, path, args, updateArgs }) => {
      const found = COMPONENTS.find((it) => it.key === component);
      if (!found) return null;
      const row = (control, key, label) => {
        const value = args[key] ?? control.value;
        const change = (next) => choose(args, updateArgs, key, next);
        const options = control.type === 'slot'
          ? [['', '(placeholder)'], ...COMPONENTS.map((it) => [it.key, it.name])]
          : control.options;
        return h('div', { key },
          h('label', { style: { display: 'flex', gap: 8, padding: 4, alignItems: 'center' } },
            h('span', { style: { width: 140 } }, label),
            control.type === 'icon' || control.type === 'image'
              ? h(IconButton, {
                  kind: control.type, chosen: value, nullable: control.nullable,
                  used: control.used, onChoose: change,
                })
              : input({ ...control, options }, value, change)),
          (control.cases?.[value] ?? []).map((field) =>
            row(field, `${'$'}{key}-${'$'}{value}-${'$'}{field.name}`, `↳ ${'$'}{field.name}`)),
          control.type === 'slot' && value && h(Parameters, { component: value, path: key, args, updateArgs }));
      };
      return h('div', { style: { padding: '4px 0 4px 12px' } },
        found.controls.map((control) => row(control, `${'$'}{path}-${'$'}{control.name}`, control.name)));
    };
    """
        .trimIndent()
