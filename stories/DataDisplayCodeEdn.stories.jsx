import React from "react";
import {
  DataDisplayAndCodeStory,
  EdnInspectorStory,
} from "../target/storybook-cljs/stories.js";

export default {
  title: "Data Display/Code & EDN Inspector",
  component: DataDisplayAndCodeStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const DataDisplayAndCode = {};

export const EdnInspector = {
  render: (args) => <EdnInspectorStory {...args} />,
};
