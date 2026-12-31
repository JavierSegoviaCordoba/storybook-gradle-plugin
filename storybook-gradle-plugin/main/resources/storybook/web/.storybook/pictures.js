import { useSyncExternalStore } from 'react';

// By kind: the canvas is heavy, so it draws them once, out of sight, while Storybook is open
const stores = {};

const start = (kind) => {
  const store = { state: { pictures: {}, error: undefined }, listeners: new Set() };
  const frame = document.createElement('iframe');
  frame.title = `${kind}s`;
  frame.ariaHidden = 'true';
  frame.tabIndex = -1;
  frame.src = `painter/index.html?id=${kind}s`;
  frame.style.cssText = 'position: fixed; width: 64px; height: 64px; opacity: 0; pointer-events: none';
  const change = (state) => {
    store.state = { ...store.state, ...state };
    store.listeners.forEach((listener) => listener());
  };
  window.addEventListener('message', (event) => {
    if (event.source !== frame.contentWindow) return;
    const { type, keys, drawings, failed, message } = event.data;
    if (type === 'assets') {
      change({
        pictures: Object.fromEntries(keys.map((key, index) => [key, drawings[index]])),
        error: failed.length > 0 ? `Can't be drawn: ${failed.join(', ')}` : undefined,
      });
    }
    if (type === 'error') change({ error: message });
  });
  document.body.append(frame);
  store.subscribe = (listener) => {
    store.listeners.add(listener);
    return () => store.listeners.delete(listener);
  };
  return store;
};

/** The drawings of the icons or images by their key, as they come, and what went wrong. */
export const usePictures = (kind) => {
  stores[kind] ??= start(kind);
  const store = stores[kind];
  return useSyncExternalStore(store.subscribe, () => store.state);
};
