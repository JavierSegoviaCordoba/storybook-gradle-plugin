package com.javiersc.storybook.gradle.internal

/**
 * The menu that opens by the empty slot that is clicked, at any depth: its path says which one it
 * is.
 */
internal val POPOVER_JS: String =
    """
    import React, { useEffect, useState } from 'react';
    import { useArgs, useChannel, useGlobals, useParameter } from 'storybook/manager-api';
    import { useTheme } from 'storybook/theming';
    import { COMPONENTS } from './components.js';
    import { Parameters } from './parameters.js';
    import { Picker, Preview, choose, valuesOf } from './picker.js';

    const h = React.createElement;
    const line = '1px solid rgba(128, 128, 128, 0.25)';
    const WIDTH = 640;
    const HEIGHT = 420;

    // Whether the slot of `path` also takes nothing
    const nullable = (path, slots, args) => {
      const names = path.split('-');
      let found = slots.find((it) => it.name === names[0]);
      for (let index = 1; index < names.length; index++) {
        const inside = args[names.slice(0, index).join('-')];
        found = COMPONENTS.find((it) => it.key === inside)
          ?.controls.find((it) => it.name === names[index]);
      }
      return Boolean(found?.nullable);
    };

    // What the preview says is of its own window, which is inside this one
    const place = ({ x, y }) => {
      const frame = document.getElementById('storybook-preview-iframe');
      const bounds = frame.getBoundingClientRect();
      const scale = bounds.width / frame.offsetWidth;
      const clamp = (value, room) => Math.max(8, Math.min(value, room - 8));
      return {
        left: clamp(bounds.left + x * scale - WIDTH, window.innerWidth - WIDTH),
        top: clamp(bounds.top + y * scale + 8, window.innerHeight - HEIGHT),
      };
    };

    export const Popover = () => {
      const theme = useTheme();
      const slots = useParameter('slots', []);
      const [args, updateArgs] = useArgs();
      const [globals] = useGlobals();
      const [open, setOpen] = useState();
      const [over, setOver] = useState();
      useChannel({
        'kotlin/slot': (slot) => {
          setOver(undefined);
          setOpen({ path: slot.path, ...place(slot) });
        },
      });
      useEffect(() => {
        const close = (event) => event.key === 'Escape' && setOpen(undefined);
        window.addEventListener('keydown', close);
        return () => window.removeEventListener('keydown', close);
      }, []);
      if (!open) return null;

      const chosen = args[open.path] ?? '';
      const component = COMPONENTS.find((it) => it.key === chosen);
      return h('div', {
        onClick: () => setOpen(undefined),
        style: { position: 'fixed', inset: 0, zIndex: 1000 },
      }, h('div', {
        onClick: (event) => event.stopPropagation(),
        style: {
          position: 'fixed', left: open.left, top: open.top, width: WIDTH, height: HEIGHT,
          display: 'flex', overflow: 'hidden', borderRadius: 12, border: line,
          background: theme.background.content, color: theme.color.defaultText,
          boxShadow: '0 10px 34px rgba(0, 0, 0, 0.35)', fontSize: 13,
        },
      },
        h('div', { style: { width: 220, overflow: 'auto', borderRight: line } },
          h(Picker, {
            chosen,
            nullable: nullable(open.path, slots, args),
            onChoose: (key) => choose(args, updateArgs, open.path, key),
            onOver: setOver,
          })),
        h('div', { style: { flex: 1, display: 'flex', flexDirection: 'column', minWidth: 0 } },
          h('div', { style: { padding: '8px 12px', opacity: 0.7 } },
            `${'$'}{open.path} · ${'$'}{(over ?? component)?.name ?? ''}`),
          h('div', { style: { height: 200, flexShrink: 0, borderBottom: line } },
            h(Preview, {
              component: over ?? component,
              values: !over || over.key === chosen
                ? { ...globals, ...valuesOf(args, open.path) } : globals,
            })),
          h('div', { style: { flex: 1, overflow: 'auto' } },
            h(Parameters, { component: chosen, path: open.path, args, updateArgs })))));
    };
    """
        .trimIndent()
