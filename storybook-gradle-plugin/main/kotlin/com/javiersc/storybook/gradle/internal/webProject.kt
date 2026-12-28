package com.javiersc.storybook.gradle.internal

import groovy.json.JsonOutput

internal val PACKAGE_JSON: String =
    """
    {
      "name": "storybook",
      "private": true,
      "type": "module",
      "scripts": {
        "dev": "storybook dev -p 6006",
        "build": "storybook build -o ../site",
        "painter": "vite build --config painter.vite.js"
      },
      "devDependencies": {
        "@storybook/addon-docs": "11.1.1",
        "@storybook/html-vite": "11.1.1",
        "storybook": "11.1.1",
        "vite": "8.4.6"
      }
    }
    """
        .trimIndent()

/** Packs what draws the stories, resolving the libraries of JavaScript that Kotlin installed. */
internal fun painterViteJs(linked: String): String =
    """
    import { fileURLToPath } from 'node:url';

    const here = (path) => fileURLToPath(new URL(path, import.meta.url));

    export default {
      root: ${JsonOutput.toJson(linked)},
      base: './',
      publicDir: here('./public'),
      logLevel: 'warn',
      build: {
        outDir: here('./painter'),
        emptyOutDir: true,
        target: 'esnext',
        minify: false,
      },
    };
    """
        .trimIndent()

internal val MAIN_JS: String =
    """
    export default {
      stories: ['../stories/*.stories.js'],
      addons: ['@storybook/addon-docs'],
      framework: '@storybook/html-vite',
      staticDirs: [{ from: '../painter', to: '/painter' }],
      // They draw over HTML, and what is painted in a canvas is none for them
      features: { measure: false, outline: false },
      // By name, the components first, then the screens and the tokens
      storySorts: [{ method: 'alphabetical', order: ['Components', 'Screens', 'Tokens'] }],
    };
    """
        .trimIndent()

internal fun previewJs(docs: Boolean, theme: StorybookTheme?): String {
    val parameters: List<StorybookParameter> = theme?.parameters.orEmpty()
    val globals: Map<String, Any> = parameters.associate { parameter ->
        val items: List<String> =
            if (parameter.type == "boolean") listOf("false", "true") else parameter.options
        "theme_${parameter.name}" to
            mapOf(
                "toolbar" to
                    mapOf("title" to parameter.name, "items" to items, "dynamicTitle" to true)
            )
    }
    val initial: Map<String, String> = parameters.associate { "theme_${it.name}" to it.value }
    val preview: Map<String, Any> = buildMap {
        if (docs) put("tags", listOf("autodocs"))
        put("globalTypes", globals)
        put("initialGlobals", initial)
        // The canvas fills the area, and leaves the room itself.
        // What is saved from the controls would go to files that the next build writes again
        put(
            "parameters",
            mapOf("layout" to "fullscreen", "controls" to mapOf("disableSaveFromUI" to true)),
        )
    }
    return "export default ${JsonOutput.toJson(preview)};"
}

internal val STORY_JS: String =
    """
    import { action } from 'storybook/actions';
    import { addons, useArgs } from 'storybook/preview-api';

    const frames = new WeakMap();

    const send = (frame) => {
      const values = Object.entries(frame.values)
        .filter(([, value]) => value !== undefined)
        .map(([name, value]) => `${'$'}{encodeURIComponent(name)}=${'$'}{encodeURIComponent(value)}`);
      // Storybook only writes the code again when the element changes
      frame.element.dataset.values = values.join('&');
      frame.element.contentWindow?.postMessage(frame.element.dataset.values, location.origin);
    };

    // As in Compose, `onCheckedChange` is what changes `checked`: its control follows it
    const called = (frame, name, values) => {
      action(name)(...values);
      // `edit-onCheckedChange` is of the component in the slot `edit`: it changes `edit-checked`
      const [, path = '', changed] = name.match(/^(.*-)?on([^-]+)Change$/) ?? [];
      if (!changed || values.length !== 1) return;
      const argument = path + changed[0].toLowerCase() + changed.slice(1);
      if (!path && !(argument in frame.args)) return;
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

    const create = (id) => {
      const element = document.createElement('iframe');
      element.src = `painter/index.html?id=${'$'}{encodeURIComponent(id)}`;
      element.style.cssText = 'display: block; width: 100%; border: 0';
      // One object: what answers to the frame has to see the values that are set later
      const frame = { id, element, values: {} };
      window.addEventListener('message', (event) => {
        if (event.source !== element.contentWindow) return;
        if (event.data === 'ready') send(frame);
        else if (String(event.data).startsWith('slot:')) {
          const [path, x, y] = event.data.slice(5).split('&');
          const bounds = element.getBoundingClientRect();
          addons.getChannel().emit('kotlin/slot', {
            path, x: bounds.left + Number(x), y: bounds.top + Number(y),
          });
        }
        else if (String(event.data).startsWith('action:')) {
          const [name, ...values] = event.data.slice(7).split('&');
          called(frame, name, values.map(decodeURIComponent));
        }
      });
      return frame;
    };

    export const paint = (id) => (args, context) => {
      const [, updateArgs] = useArgs();
      let frame = frames.get(context.canvasElement);
      if (!frame || frame.id !== id) {
        frame = create(id);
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
      if (parameter.type === 'string') return JSON.stringify(value).replaceAll('${'$'}', '\\${'$'}');
      if (parameter.type === 'string?') {
        return value ? written({ type: 'string' }, value) : 'null';
      }
      if (parameter.type === 'enum') return `${'$'}{parameter.enum}.${'$'}{value}`;
      if (parameter.type === 'sealed') {
        const fields = (parameter.cases?.[value] ?? []).map((field) => {
          const key = `${'$'}{path}-${'$'}{value}-${'$'}{field.name}`;
          return `${'$'}{field.name} = ${'$'}{written(field, args[key])}`;
        });
        const call = fields.length ? `(${'$'}{fields.join(', ')})` : '';
        return `${'$'}{parameter.enum}.${'$'}{value}${'$'}{call}`;
      }
      if (parameter.type === 'action') return '{}';
      if (parameter.type === 'icon' || parameter.type === 'image') {
        if (value === '-') return 'null';
        if (String(value).startsWith('data:')) return 'uploadedImage';
        return value ? value.split('-').slice(-2).join('.') : '…';
      }
      if (parameter.type === 'sample') {
        if (value === '-') return 'null';
        return value ? `{ ${'$'}{value.split('-').pop()}() }` : '…';
      }
      if (parameter.type === 'float') return `${'$'}{value}f`;
      return String(value);
    };

    export const code = (name, parameters) => (_, context) => {
      const lines = parameters.map(
        (parameter) => `    ${'$'}{parameter.name} = ${'$'}{written(parameter, context.args[parameter.name], context.args, parameter.name)},`
      );
      return `${'$'}{name}(\n${'$'}{lines.join('\n')}\n)`;
    };
    """
        .trimIndent()
