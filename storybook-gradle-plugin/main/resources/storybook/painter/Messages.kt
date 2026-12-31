@file:OptIn(ExperimentalWasmJsInterop::class)

package com.javiersc.storybook.painter

import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsArray
import kotlin.js.JsString
import kotlin.js.js
import kotlin.js.toJsArray
import kotlin.js.toJsString
import org.w3c.dom.MessageEvent

/** What the painter tells Storybook: that it listens, and what happens in the canvas. */
internal fun tellReady(): Unit =
    js("window.parent.postMessage({ type: 'ready' }, location.origin)")

/** The empty slot of [path] was clicked, whose corner is there in the pixels of the page. */
internal fun tellSlot(path: String, x: Float, y: Float): Unit =
    js("window.parent.postMessage({ type: 'slot', path: path, x: x, y: y }, location.origin)")

/** A callback of the component, with what it received. */
internal fun act(path: String, vararg values: Any?) {
    val texts: List<JsString> =
        values.map { (if (it is Enum<*>) it.name else it.toString()).toJsString() }
    tellAction(path, texts.toJsArray())
}

private fun tellAction(path: String, values: JsArray<JsString>): Unit =
    js("window.parent.postMessage({ type: 'action', path: path, values: values }, location.origin)")

/** The [drawings] of the assets of [keys], and the names of the ones that [failed]. */
internal fun tellAssets(keys: List<String>, drawings: List<String>, failed: List<String>) {
    tellAssets(keys.toJsStrings(), drawings.toJsStrings(), failed.toJsStrings())
}

private fun tellAssets(
    keys: JsArray<JsString>,
    drawings: JsArray<JsString>,
    failed: JsArray<JsString>,
): Unit =
    js(
        """window.parent.postMessage(
            { type: 'assets', keys: keys, drawings: drawings, failed: failed }, location.origin)"""
    )

private fun List<String>.toJsStrings(): JsArray<JsString> = map { it.toJsString() }.toJsArray()

internal fun decode(text: String): String = js("decodeURIComponent(text)")

internal fun textOf(event: MessageEvent): String = js("String(event.data)")
