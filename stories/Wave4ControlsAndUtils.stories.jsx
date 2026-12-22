import React from "react";
import {
  ControlsPanelStory,
  DogfoodWorkbenchStory,
  EdnInspectorStory,
  FullscreenOverlayStory,
  Wave4SkinParityStory,
} from "../target/storybook-cljs/stories.js";

export default {
  title: "Controls & Utilities/Wave 4",
  component: ControlsPanelStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const ControlsPanel = {};

export const EdnInspector = {
  render: (args) => <EdnInspectorStory {...args} />,
};

export const FullscreenOverlay = {
  render: (args) => <FullscreenOverlayStory {...args} />,
};

export const DogfoodWorkbench = {
  render: (args) => <DogfoodWorkbenchStory {...args} />,
};

export const Wave4SkinParity = {
  render: (args) => <Wave4SkinParityStory {...args} />,
};
