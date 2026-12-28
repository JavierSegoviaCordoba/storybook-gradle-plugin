package com.javiersc.storybook.gradle.internal

/** What the panel and the floating menu share: the list of components and how one is chosen. */
internal val PICKER_JS: String =
    """
    import React, { useCallback, useEffect, useRef, useState } from 'react';
    import { COMPONENTS } from './components.js';

    const h = React.createElement;

    export const choose = (args, updateArgs, path, key) => {
      // What was set inside the previous component is not of the new one
      const inside = Object.keys(args).filter((it) => it.startsWith(`${'$'}{path}-`));
      updateArgs({ ...Object.fromEntries(inside.map((it) => [it, undefined])), [path]: key });
    };

    export const Picker = ({ chosen, nullable, onChoose, onOver }) => {
      const [search, setSearch] = useState('');
      const found = COMPONENTS.filter((it) =>
        `${'$'}{it.group} ${'$'}{it.name}`.toLowerCase().includes(search.toLowerCase()));
      const groups = [...new Set(found.map((it) => it.group))];
      const row = (key, label, component) => h('button', {
        key,
        type: 'button',
        onClick: () => onChoose(key),
        onMouseEnter: () => onOver(component),
        style: {
          display: 'block', width: '100%', textAlign: 'left', padding: '4px 24px', border: 0,
          cursor: 'pointer', color: 'inherit',
          background: chosen === key ? 'rgba(2, 156, 253, 0.2)' : 'transparent',
        },
      }, label);

      return h('div', null,
        h('input', {
          placeholder: 'Search',
          value: search,
          onChange: (event) => setSearch(event.target.value),
          style: { width: 'calc(100% - 24px)', margin: 12, padding: 6 },
        }),
        row('', '(placeholder)'),
        nullable && row('-', '(none)'),
        groups.map((group) => h('div', { key: group },
          h('div', { style: { padding: '8px 12px', fontWeight: 700 } }, group || 'Components'),
          found.filter((it) => it.group === group).map((it) => row(it.key, it.name, it)))));
    };

    // What was set in the slot of `path`, without the path, as its story reads it
    export const valuesOf = (args, path) => Object.fromEntries(Object.entries(args)
      .filter(([name]) => name.startsWith(`${'$'}{path}-`))
      .map(([name, value]) => [name.slice(path.length + 1), value]));

    export const Preview = ({ component, values = {} }) => {
      const frame = useRef();
      const message = Object.entries(values)
        .filter(([, value]) => value !== undefined)
        .map(([name, value]) => `${'$'}{encodeURIComponent(name)}=${'$'}{encodeURIComponent(value)}`)
        .join('&');
      const send = useCallback(
        () => frame.current?.contentWindow?.postMessage(message, location.origin), [message]);
      useEffect(() => {
        // It says `ready` once it can listen
        const ready = (event) =>
          event.data === 'ready' && event.source === frame.current?.contentWindow && send();
        window.addEventListener('message', ready);
        send();
        return () => window.removeEventListener('message', ready);
      }, [send]);
      if (!component) return null;
      return h('iframe', {
        ref: frame,
        key: component.id,
        title: component.name,
        src: `painter/index.html?id=${'$'}{encodeURIComponent(component.id)}`,
        style: { width: '100%', height: '100%', border: 0 },
      });
    };
    """
        .trimIndent()
