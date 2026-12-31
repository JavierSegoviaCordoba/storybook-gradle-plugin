export default {
  stories: ['../stories/*.stories.js'],
  addons: ['@storybook/addon-docs'],
  framework: '@storybook/html-vite',
  staticDirs: [{ from: '../../painter', to: '/painter' }],
  // They draw over HTML, and what is painted in a canvas is none for them
  features: { measure: false, outline: false },
  // By name, the components first, then the screens and the tokens
  storySorts: [{ method: 'alphabetical', order: ['Components', 'Screens', 'Tokens'] }],
};
