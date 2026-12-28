package com.javiersc.storybook.gradle.internal

import groovy.json.JsonOutput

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
    }
    return "export default ${JsonOutput.toJson(preview)};"
}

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
      // One object: what answers to the frame has to see the values that are set later
      const frame = { id, element, values: {} };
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
        frame = create(id);
        frames.set(context.canvasElement, frame);
      }
      // What is chosen in the top bar goes to the theme
      frame.values = { ...args, ...context.globals };
      send(frame);
      return frame.element;
    };

    const written = (parameter, value) => {
      if (parameter.type === 'string') return JSON.stringify(value).replaceAll('${'$'}', '\\${'$'}');
      if (parameter.type === 'string?') {
        return value ? written({ type: 'string' }, value) : 'null';
      }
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
