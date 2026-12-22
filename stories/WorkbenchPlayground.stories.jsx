import React from "react";
import { DogfoodWorkbenchStory } from "../target/storybook-cljs/stories.js";

export default {
  title: "Workbench/Live Playground",
  component: DogfoodWorkbenchStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const DogfoodWorkbench = {};
