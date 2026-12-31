package com.javiersc.storybook.gradle.internal

import groovy.json.JsonOutput

/** Packs what draws the stories, resolving the libraries of JavaScript that Kotlin installed. */
internal fun painterViteJs(linked: String): String =
    """
    import { fileURLToPath } from 'node:url';

    const here = (path) => fileURLToPath(new URL(path, import.meta.url));

    export default {
      root: ${JsonOutput.toJson(linked)},
      base: './',
      publicDir: here('../public'),
      logLevel: 'warn',
      build: {
        outDir: here('../painter'),
        emptyOutDir: true,
        target: 'esnext',
        minify: false,
      },
    };
    """
        .trimIndent()
