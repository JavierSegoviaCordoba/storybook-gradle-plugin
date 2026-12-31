import React, { useState } from 'react';
import { Button } from 'storybook/internal/components';
import { useTheme } from 'storybook/theming';
import { ASSETS } from './components.js';
import { Row, Search, Section } from './list.js';
import { usePictures } from './pictures.js';

const h = React.createElement;

export const IconPicker = ({ kind, chosen, nullable, used = {}, onChoose, height = 280 }) => {
  const theme = useTheme();
  const [search, setSearch] = useState('');
  const { pictures, error } = usePictures(kind);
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
    h(Search, { placeholder: `Search ${kind}s`, value: search, onChange: setSearch }),
    error && h('p', { role: 'alert', style: { margin: 0, padding: '0 16px 8px' } }, error),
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
    }, `${name} ▾`),
    open && h(IconPicker, {
      kind, chosen, nullable, used, onChoose: (key) => { onChoose(key); setOpen(false); },
    }));
};
