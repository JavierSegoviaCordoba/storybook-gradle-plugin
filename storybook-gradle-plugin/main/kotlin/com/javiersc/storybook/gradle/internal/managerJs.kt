package com.javiersc.storybook.gradle.internal

/** The panel `Generated`, next to the controls, with the whole function of the component. */
internal val MANAGER_JS: String =
    """
    import React from 'react';
    import { AddonPanel, SyntaxHighlighter } from 'storybook/internal/components';
    import { addons, types, useParameter } from 'storybook/manager-api';

    import { Order } from './order.js';
    import { Popover } from './popover.js';
    import { Slots } from './slots.js';

    const Generated = () =>
      React.createElement(
        SyntaxHighlighter,
        { language: 'kotlin', copyable: true, padded: true },
        useParameter('generated', '')
      );

    addons.register('kotlin/generated', () => {
      addons.add('kotlin/order', {
        type: types.TOOL,
        title: 'Order',
        match: ({ viewMode }) => viewMode === 'story' || viewMode === 'docs',
        render: () => React.createElement(Order),
      });
      // A tool is always there, whatever panel is shown
      addons.add('kotlin/slots/popover', {
        type: types.TOOL,
        title: 'Slot menu',
        match: ({ viewMode }) => viewMode === 'story',
        render: () => React.createElement(Popover),
      });
      addons.add('kotlin/slots/panel', {
        type: types.PANEL,
        title: 'Slots',
        render: ({ active }) =>
          React.createElement(AddonPanel, { active: !!active }, React.createElement(Slots)),
      });
      addons.add('kotlin/generated/panel', {
        type: types.PANEL,
        title: 'Generated',
        render: ({ active }) =>
          React.createElement(AddonPanel, { active: !!active }, React.createElement(Generated)),
      });
    });
    """
        .trimIndent()
