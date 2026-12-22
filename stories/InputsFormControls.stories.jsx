import React from "react";
import {
  ControlsPanelStory,
  SelectAndFormStory,
  Wave4SkinParityStory,
} from "../target/storybook-cljs/stories.js";

export default {
  title: "Inputs/Form & Controls",
  component: SelectAndFormStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const SelectAndForm = {};

export const ControlsPanel = {
  render: (args) => <ControlsPanelStory {...args} />,
};

export const ControlsSkinParity = {
  render: (args) => <Wave4SkinParityStory {...args} />,
};
