import React from "react";
import { SplitViewStory } from "../target/storybook-cljs/stories.js";

export default {
  title: "Layout/Split View",
  component: SplitViewStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const SplitView = {};
