/** @type {import('@storybook/react-vite').StorybookConfig} */
const config = {
  framework: "@storybook/react-vite",
  stories: ["../stories/**/*.stories.@(js|jsx|mjs)"],
  core: {
    disableTelemetry: true,
  },
};

export default config;
