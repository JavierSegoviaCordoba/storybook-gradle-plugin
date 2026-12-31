import React, { useState } from 'react';
import { useArgs, useParameter } from 'storybook/manager-api';
import { COMPONENTS } from './components.js';
import { Parameters } from './parameters.js';
import { Picker, Preview, choose } from './picker.js';
import { Row } from './list.js';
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
    h('div', { style: { width: 140, paddingTop: 8, borderRight: line } }, slots.map((it) =>
      h(Row, {
        key: it.name,
        label: it.name,
        selected: it.name === current.name,
        onClick: () => setSlot(it.name),
      }))),
    h('div', { style: { width: 260, overflow: 'auto', borderRight: line } },
      current.asset ? h(IconPicker, {
        kind: current.asset,
        chosen: args[current.name] ?? '',
        nullable: current.nullable,
        used: current.used,
        height: '100%',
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
