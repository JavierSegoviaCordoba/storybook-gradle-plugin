import { action } from 'storybook/actions';
import { addons, useArgs } from 'storybook/preview-api';

import { ASSETS, COMPONENTS } from './.storybook/components.js';

// The frame of each canvas of Storybook, and of each iframe
const frames = new WeakMap();

const send = (frame) => {
  const values = Object.entries(frame.values)
    .filter(([, value]) => value !== undefined)
    .map(([name, value]) => `${encodeURIComponent(name)}=${encodeURIComponent(value)}`);
  // Storybook only writes the code again when the element changes
  frame.element.dataset.values = values.join('&');
  frame.element.contentWindow?.postMessage(frame.element.dataset.values, location.origin);
};

// The argument whose new value the callback of `path` gives, as `checked` of `onCheckedChange`
const changedBy = (frame, path) => {
  // `edit-onCheckedChange` is of the component in the slot `edit`: it changes `edit-checked`
  const names = path.split('-');
  const name = names.pop();
  const slot = names.join('-');
  const changes = slot
    ? COMPONENTS.find((it) => it.key === frame.args[slot])?.changes
    : frame.changes;
  return changes?.[name] && [...names, changes[name]].join('-');
};

// As in Compose, the control of what a callback changes follows it
const called = (frame, path, values) => {
  action(path)(...values);
  const argument = changedBy(frame, path);
  if (!argument) return;
  const [value] = values;
  const current = frame.args[argument]
    ?? (value === 'true' || value === 'false' ? value === 'true' : value);
  const next =
    typeof current === 'boolean' ? value === 'true'
    : typeof current === 'number' ? Number(value)
    : value;
  frame.updateArgs({ [argument]: next });
};

// Any way of writing a colour ends as #rrggbb, which is what the canvas reads
const hex = (color) => {
  const context = document.createElement('canvas').getContext('2d');
  context.fillStyle = color;
  return context.fillStyle.startsWith('#') ? context.fillStyle : undefined;
};

// What Storybook would paint behind the story, which the canvas paints itself
const backdrop = (context) => {
  const chosen = context.globals.backgrounds ?? {};
  const options = context.parameters.backgrounds?.options
    ?? { light: { value: '#F8F8F8' }, dark: { value: '#333333' } };
  const color = options[chosen.value]?.value;
  return {
    ...(color && { 'storybook.background': hex(color) }),
    'storybook.grid': String(Boolean(chosen.grid)),
  };
};

// One for every story: what a frame says is only of its own
window.addEventListener('message', (event) => {
  const element = [...document.getElementsByTagName('iframe')]
    .find((it) => it.contentWindow === event.source);
  const frame = element && frames.get(element);
  if (!frame) return;
  const { type, path, x, y, values } = event.data;
  if (type === 'ready') send(frame);
  if (type === 'action') called(frame, path, values);
  if (type === 'slot') {
    const bounds = element.getBoundingClientRect();
    addons.getChannel().emit('kotlin/slot', { path, x: bounds.left + x, y: bounds.top + y });
  }
});

const create = (id, changes) => {
  const element = document.createElement('iframe');
  element.src = `painter/index.html?id=${encodeURIComponent(id)}`;
  element.style.cssText = 'display: block; width: 100%; border: 0';
  // One object: what answers to the frame has to see the values that are set later
  const frame = { id, element, changes, values: {} };
  frames.set(element, frame);
  return frame;
};

export const paint = (id, changes = {}) => (args, context) => {
  const [, updateArgs] = useArgs();
  let frame = frames.get(context.canvasElement);
  if (!frame || frame.id !== id) {
    frame = create(id, changes);
    frames.set(context.canvasElement, frame);
  }
  frame.args = args;
  frame.updateArgs = updateArgs;
  frame.element.style.height = context.viewMode === 'docs' ? '240px' : '100vh';
  // What is chosen in the top bar goes to the theme
  frame.values = { ...args, ...context.globals, ...backdrop(context) };
  send(frame);
  return frame.element;
};

const written = (parameter, value, args, path) => {
  if (parameter.type === 'string') return JSON.stringify(value).replaceAll('$', '\\$');
  if (parameter.type === 'string?') {
    return value ? written({ type: 'string' }, value) : 'null';
  }
  if (parameter.type === 'enum') return parameter.entries[value];
  if (parameter.type === 'sealed') {
    const chosen = parameter.cases[value];
    const fields = chosen.fields.map((field) => {
      const key = `${path}-${value}-${field.name}`;
      return `${field.kotlin} = ${written(field, args[key])}`;
    });
    const call = fields.length ? `(${fields.join(', ')})` : '';
    return `${chosen.written}${call}`;
  }
  if (parameter.type === 'action') return '{}';
  if (parameter.type === 'icon' || parameter.type === 'image') {
    if (value === '-') return 'null';
    if (String(value).startsWith('data:')) return 'uploadedImage';
    return ASSETS.find((it) => it.key === value)?.written ?? '…';
  }
  if (parameter.type === 'sample') {
    if (value === '-') return 'null';
    const component = COMPONENTS.find((it) => it.key === value);
    return component ? `{ ${component.call}() }` : '…';
  }
  if (parameter.type === 'float') return `${value}f`;
  return String(value);
};

export const code = (name, parameters) => (_, context) => {
  const lines = parameters.map(
    (parameter) => `    ${parameter.kotlin} = ${written(parameter, context.args[parameter.name], context.args, parameter.name)},`
  );
  return `${name}(\n${lines.join('\n')}\n)`;
};
