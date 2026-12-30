package com.javiersc.storybook.gradle.internal

/**
 * The icons or images of the project, first the ones in use, with a search box over them; an image
 * can also be uploaded from the computer. The canvas draws them, out of sight, and they are listed
 * as pictures.
 */
internal val ICONS_JS: String =
    """
    import React, { useEffect, useRef, useState } from 'react';
    import { Button } from 'storybook/internal/components';
    import { useTheme } from 'storybook/theming';
    import { ASSETS } from './components.js';
    import { Row, Search, Section } from './list.js';

    const h = React.createElement;

    // The pictures of each kind, once the canvas has drawn them
    const drawn = {};

    const usePictures = (kind) => {
      const frame = useRef();
      const [pictures, setPictures] = useState(drawn[kind] ?? {});
      useEffect(() => {
        const heard = (event) => {
          const data = String(event.data);
          if (event.source !== frame.current?.contentWindow || !data.startsWith('assets:')) return;
          drawn[kind] = Object.fromEntries(data.slice(7).split(' ').map((it) => it.split('*')));
          setPictures(drawn[kind]);
        };
        window.addEventListener('message', heard);
        return () => window.removeEventListener('message', heard);
      }, [kind]);
      const painter = h('iframe', {
        ref: frame,
        title: kind,
        'aria-hidden': true,
        tabIndex: -1,
        src: `painter/index.html?id=${'$'}{kind}s`,
        style: { position: 'absolute', width: 64, height: 64, opacity: 0, pointerEvents: 'none' },
      });
      return [pictures, painter];
    };

    export const IconPicker = ({ kind, chosen, nullable, used = {}, onChoose, height = 280 }) => {
      const theme = useTheme();
      const [search, setSearch] = useState('');
      const [pictures, painter] = usePictures(kind);
      const found = ASSETS.filter((it) =>
        it.type === kind && it.name.toLowerCase().includes(search.toLowerCase()));
      const inUse = found.filter((it) => used[it.key]).sort((a, b) => used[b.key] - used[a.key]);
      const side = kind === 'image' ? 48 : 20;
      const row = (asset, count) => h(Row, {
        key: asset.key,
        label: asset.name,
        count,
        selected: chosen === asset.key,
        onClick: () => onChoose(asset.key),
        picture: h('span', { style: { display: 'flex', width: side, height: side, flex: 'none' } },
          pictures[asset.key] && h('img', {
            alt: '',
            src: pictures[asset.key],
            style: {
              width: '100%', height: '100%', objectFit: 'contain',
              // The icons are drawn black
              filter: kind === 'icon' && theme.base === 'dark' ? 'invert(1) hue-rotate(180deg)' : 'none',
            },
          })),
      });
      const upload = (event) => {
        const reader = new FileReader();
        reader.onload = () => onChoose(reader.result);
        if (event.target.files[0]) reader.readAsDataURL(event.target.files[0]);
      };
      return h('div', { style: { display: 'flex', flexDirection: 'column', height, position: 'relative' } },
        painter,
        h(Search, { placeholder: `Search ${'$'}{kind}s`, value: search, onChange: setSearch }),
        h('div', { style: { flex: 1, overflow: 'auto', paddingBottom: 8 } },
          h(Row, { label: 'Sample', selected: chosen === '', onClick: () => onChoose('') }),
          nullable && h(Row, { label: 'None', selected: chosen === '-', onClick: () => onChoose('-') }),
          kind === 'image' && h('label', {
            style: { display: 'block', padding: '5px 16px', cursor: 'pointer' },
          }, 'Upload… ', h('input', {
            type: 'file', accept: 'image/png,image/jpeg,image/webp', onChange: upload,
          })),
          inUse.length > 0 && h(Section, { title: 'In use', forced: search !== '' },
            inUse.map((it) => row(it, used[it.key]))),
          h(Section, { title: 'All', forced: search !== '' }, found.map((it) => row(it)))));
    };

    export const IconButton = ({ kind, chosen, nullable, used, onChoose }) => {
      const [open, setOpen] = useState(false);
      const name = ASSETS.find((it) => it.key === chosen)?.name
        ?? (chosen === '-' ? 'None' : chosen ? 'Uploaded' : 'Sample');
      return h('div', { style: { width: 220 } },
        h(Button, {
          type: 'button', variant: 'outline', size: 'small', ariaLabel: false,
          onClick: () => setOpen(!open), style: { width: '100%' },
        }, `${'$'}{name} ▾`),
        open && h(IconPicker, {
          kind, chosen, nullable, used, onChoose: (key) => { onChoose(key); setOpen(false); },
        }));
    };
    """
        .trimIndent()
