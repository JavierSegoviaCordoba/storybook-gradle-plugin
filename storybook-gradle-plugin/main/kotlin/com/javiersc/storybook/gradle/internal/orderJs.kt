package com.javiersc.storybook.gradle.internal

/**
 * The button `Order` of the top bar: the components by name or by how much they are used. The
 * sidebar of Storybook has one order only.
 */
internal val ORDER_JS: String =
    """
    import React, { useState } from 'react';
    import { Button } from 'storybook/internal/components';
    import { useStorybookApi } from 'storybook/manager-api';

    import { USES } from './uses.js';

    const h = React.createElement;

    const byName = (a, b) => a.name.localeCompare(b.name, undefined, { numeric: true });

    const ORDERS = [
      ['A → Z', byName],
      ['Z → A', (a, b) => byName(b, a)],
      ['Most used', (a, b) => b.uses - a.uses || byName(a, b)],
    ];

    export const Order = () => {
      const api = useStorybookApi();
      const [open, setOpen] = useState(false);
      const [order, setOrder] = useState(0);
      const row = (component) =>
        h('button', {
          key: component.title,
          onClick: () => {
            api.selectStory(component.title, component.name);
            setOpen(false);
          },
          style: {
            display: 'flex', gap: 12, width: '100%', boxSizing: 'border-box', padding: '6px 12px',
            border: 0,
            background: 'none', color: 'inherit', cursor: 'pointer', textAlign: 'left',
          },
        },
          h('span', { style: { flex: 1 } }, component.name),
          h('span', { style: { opacity: 0.6 } }, component.group),
          h('b', { style: { minWidth: 28, textAlign: 'right' } }, component.uses));
      return h('div', { style: { position: 'relative' } },
        h(Button, { variant: 'ghost', ariaLabel: false, onClick: () => setOpen(!open) },
          '⇅ Order'),
        open && h('div', {
          style: {
            position: 'fixed', top: 44, marginLeft: -8, width: 380, maxHeight: '70vh',
            overflow: 'auto', zIndex: 1000, background: 'Canvas', color: 'CanvasText',
            borderRadius: 8, boxShadow: '0 4px 24px #0004', padding: '8px 0',
          },
        },
          h('div', { style: { display: 'flex', gap: 4, padding: '0 8px 8px' } },
            ORDERS.map(([name], index) =>
              h(Button, {
                key: name, ariaLabel: false, size: 'small',
                variant: index === order ? 'solid' : 'outline',
                onClick: () => setOrder(index),
              }, name))),
          [...USES].sort(ORDERS[order][1]).map(row)));
    };
    """
        .trimIndent()
