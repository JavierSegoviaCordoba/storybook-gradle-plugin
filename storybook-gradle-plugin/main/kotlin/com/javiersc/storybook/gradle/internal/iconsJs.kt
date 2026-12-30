package com.javiersc.storybook.gradle.internal

/**
 * The icons or images of the project, drawn by the canvas itself, with a search box over them; an
 * image can also be uploaded from the computer.
 */
internal val ICONS_JS: String =
    """
    import React, { useCallback, useEffect, useRef, useState } from 'react';
    import { ASSETS } from './components.js';

    const h = React.createElement;

    export const IconPicker = ({ kind, chosen, nullable, used = {}, onChoose }) => {
      const frame = useRef();
      const [search, setSearch] = useState('');
      const counted = Object.entries(used).map(([key, times]) => `${'$'}{key}*${'$'}{times}`).join(',');
      const message = `q=${'$'}{encodeURIComponent(search)}&chosen=${'$'}{encodeURIComponent(chosen)}`
        + `&used=${'$'}{encodeURIComponent(counted)}`;
      const send = useCallback(
        () => frame.current?.contentWindow?.postMessage(message, location.origin), [message]);
      const choose = useRef(onChoose);
      choose.current = onChoose;
      useEffect(() => {
        const heard = (event) => {
          if (event.source !== frame.current?.contentWindow) return;
          if (event.data === 'ready') send();
          else if (String(event.data).startsWith('asset:')) choose.current(event.data.slice(6));
        };
        window.addEventListener('message', heard);
        send();
        return () => window.removeEventListener('message', heard);
      }, [send]);
      const option = (key, label) => h('button', {
        type: 'button',
        onClick: () => onChoose(key),
        style: { marginRight: 6, fontWeight: chosen === key ? 700 : 400, cursor: 'pointer' },
      }, label);
      const upload = (event) => {
        const reader = new FileReader();
        reader.onload = () => onChoose(reader.result);
        if (event.target.files[0]) reader.readAsDataURL(event.target.files[0]);
      };
      return h('div', { style: { display: 'flex', flexDirection: 'column', height: 280 } },
        h('input', {
          placeholder: `Search ${'$'}{kind}s`,
          value: search,
          onChange: (event) => setSearch(event.target.value),
          style: { margin: 8, padding: 6 },
        }),
        h('div', { style: { padding: '0 8px 6px' } },
          option('', '(sample)'), nullable && option('-', '(none)'),
          kind === 'image' && h('label', { style: { cursor: 'pointer' } },
            'Upload: ',
            h('input', { type: 'file', accept: 'image/png,image/jpeg,image/webp', onChange: upload }))),
        h('iframe', {
          ref: frame,
          title: kind,
          src: `painter/index.html?id=${'$'}{kind}s`,
          style: { flex: 1, width: '100%', border: 0 },
        }));
    };

    export const IconButton = ({ kind, chosen, nullable, used, onChoose }) => {
      const [open, setOpen] = useState(false);
      const name = ASSETS.find((it) => it.key === chosen)?.name
        ?? (chosen === '-' ? '(none)' : chosen ? 'uploaded' : '(sample)');
      return h('div', { style: { width: 220 } },
        h('button', { type: 'button', onClick: () => setOpen(!open), style: { width: '100%' } },
          `${'$'}{name} ▾`),
        open && h(IconPicker, {
          kind, chosen, nullable, used, onChoose: (key) => { onChoose(key); setOpen(false); },
        }));
    };
    """
        .trimIndent()
