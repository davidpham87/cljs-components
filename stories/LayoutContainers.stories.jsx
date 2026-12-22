import React from "react";
import { LayoutAndHeadersStory } from "../target/storybook-cljs/stories.js";

export default {
  title: "Layout/Containers & Headers",
  component: LayoutAndHeadersStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const LayoutAndHeaders = {};
