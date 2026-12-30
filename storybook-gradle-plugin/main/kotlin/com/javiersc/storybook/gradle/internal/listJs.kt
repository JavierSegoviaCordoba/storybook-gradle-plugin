package com.javiersc.storybook.gradle.internal

/** The search, the folding sections and the rows of the lists, with the look of Storybook. */
internal val LIST_JS: String =
    """
    import React, { useState } from 'react';
    import { Form } from 'storybook/internal/components';
    import { useTheme } from 'storybook/theming';

    const h = React.createElement;

    export const Search = ({ placeholder, value, onChange }) =>
      h('div', { style: { padding: 8 } }, h(Form.Input, {
        type: 'search',
        size: '100%',
        placeholder,
        'aria-label': placeholder,
        value,
        onChange: (event) => onChange(event.target.value),
      }));

    export const Row = ({ label, picture, count, selected, onClick, onOver }) => {
      const theme = useTheme();
      const [over, setOver] = useState(false);
      return h('button', {
        type: 'button',
        'aria-pressed': Boolean(selected),
        onClick,
        onMouseEnter: () => { setOver(true); onOver?.(); },
        onMouseLeave: () => setOver(false),
        style: {
          display: 'flex', alignItems: 'center', gap: 8, width: 'calc(100% - 16px)',
          margin: '0 8px', padding: '5px 8px', border: 0, borderRadius: 4, cursor: 'pointer',
          textAlign: 'left', font: 'inherit',
          color: selected ? theme.color.secondary : theme.color.defaultText,
          fontWeight: selected ? 700 : 400,
          background: selected || over ? theme.background.hoverable : 'transparent',
        },
      },
        picture,
        h('span', { style: { flex: 1, overflow: 'hidden', textOverflow: 'ellipsis' } }, label),
        count !== undefined && h('span', {
          style: {
            minWidth: 20, padding: '0 6px', borderRadius: 10, textAlign: 'center',
            fontSize: theme.typography.size.s1, color: theme.textMutedColor,
            border: `1px solid ${'$'}{theme.appBorderColor}`,
          },
        }, count));
    };

    // What was folded stays so on going to another component
    const folded = new Set();

    export const Section = ({ title, forced, children }) => {
      const theme = useTheme();
      const [closed, setClosed] = useState(folded.has(title));
      // A search shows what it finds, also inside what is folded
      const open = forced || !closed;
      const toggle = () => {
        if (closed) folded.delete(title);
        else folded.add(title);
        setClosed(!closed);
      };
      return h('div', null,
        h('button', {
          type: 'button',
          'aria-expanded': open,
          onClick: toggle,
          style: {
            display: 'flex', gap: 6, width: '100%', padding: '10px 12px 4px', border: 0,
            background: 'transparent', cursor: 'pointer', textAlign: 'left',
            color: theme.textMutedColor, fontFamily: 'inherit', fontWeight: 700,
            fontSize: theme.typography.size.s1, letterSpacing: '0.16em', textTransform: 'uppercase',
          },
        }, h('span', { style: { width: 10 } }, open ? '▾' : '▸'), title),
        open && children);
    };
    """
        .trimIndent()
