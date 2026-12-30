package com.javiersc.storybook.gradle.internal

/** What the panel and the floating menu share: the list of components and how one is chosen. */
internal val PICKER_JS: String =
    """
    import React, { useCallback, useEffect, useRef, useState } from 'react';
    import { COMPONENTS } from './components.js';
    import { Row, Search, Section } from './list.js';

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
      const row = (key, label, component) => h(Row, {
        key,
        label,
        selected: chosen === key,
        onClick: () => onChoose(key),
        onOver: () => onOver(component),
      });

      return h('div', { style: { paddingBottom: 8 } },
        h(Search, { placeholder: 'Search components', value: search, onChange: setSearch }),
        row('', 'Placeholder'),
        nullable && row('-', 'None'),
        groups.map((group) => h(Section, {
          key: group, title: group || 'Components', forced: search !== '',
        }, found.filter((it) => it.group === group).map((it) => row(it.key, it.name, it)))));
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
