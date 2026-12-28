package com.javiersc.storybook.gradle.internal

internal val PACKAGE_JSON: String =
    """
    {
      "name": "storybook",
      "private": true,
      "type": "module",
      "scripts": { "dev": "storybook dev -p 6006", "build": "storybook build -o ../site" },
      "devDependencies": {
        "@storybook/addon-docs": "11.1.1",
        "@storybook/html-vite": "11.1.1",
        "storybook": "11.1.1",
        "vite": "8.4.6"
      }
    }
    """
        .trimIndent()

internal val MAIN_JS: String =
    """
    export default {
      stories: ['../stories/*.stories.js'],
      addons: ['@storybook/addon-docs'],
      framework: '@storybook/html-vite',
      staticDirs: [{ from: '../painter', to: '/painter' }],
    };
    """
        .trimIndent()

internal fun previewJs(docs: Boolean): String =
    if (docs) "export default { tags: ['autodocs'] };" else "export default {};"

internal val STORY_JS: String =
    """
    import { action } from 'storybook/actions';

    const frames = new WeakMap();

    const send = (frame) => {
      const values = Object.entries(frame.values)
        .filter(([, value]) => value !== undefined)
        .map(([name, value]) => `${'$'}{encodeURIComponent(name)}=${'$'}{encodeURIComponent(value)}`);
      // Storybook only writes the code again when the element changes
      frame.element.dataset.values = values.join('&');
      frame.element.contentWindow?.postMessage(frame.element.dataset.values, location.origin);
    };

    const create = (id) => {
      const element = document.createElement('iframe');
      element.src = `painter/index.html?id=${'$'}{encodeURIComponent(id)}`;
      element.style.cssText = 'width: 100%; height: 240px; border: 0';
      const frame = { element, values: {} };
      window.addEventListener('message', (event) => {
        if (event.source !== element.contentWindow) return;
        if (event.data === 'ready') send(frame);
        else if (String(event.data).startsWith('action:')) action(event.data.slice(7))();
      });
      return frame;
    };

    export const paint = (id) => (args, context) => {
      let frame = frames.get(context.canvasElement);
      if (!frame || frame.id !== id) {
        frame = { ...create(id), id };
        frames.set(context.canvasElement, frame);
      }
      frame.values = args;
      send(frame);
      return frame.element;
    };

    const written = (parameter, value) => {
      if (parameter.type === 'string') return JSON.stringify(value).replaceAll('${'$'}', '\\${'$'}');
      if (parameter.type === 'enum') return `${'$'}{parameter.enum}.${'$'}{value}`;
      if (parameter.type === 'action') return '{}';
      if (parameter.type === 'slot') return '{ … }';
      if (parameter.type === 'icon') return 'icon';
      if (parameter.type === 'float') return `${'$'}{value}f`;
      return String(value);
    };

    export const code = (name, parameters) => (_, context) => {
      const lines = parameters.map(
        (parameter) => `    ${'$'}{parameter.name} = ${'$'}{written(parameter, context.args[parameter.name])},`
      );
      return `${'$'}{name}(\n${'$'}{lines.join('\n')}\n)`;
    };
    """
        .trimIndent()
