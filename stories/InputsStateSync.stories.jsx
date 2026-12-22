import React from "react";
import { StateSyncDemoStory } from "../target/storybook-cljs/stories.js";

export default {
  title: "Inputs/State Sync Demo",
  component: StateSyncDemoStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const StateSyncDemo = {};
