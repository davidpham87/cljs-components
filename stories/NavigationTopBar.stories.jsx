import React from "react";
import { TopBarAndDrawerStory } from "../target/storybook-cljs/stories.js";

export default {
  title: "Navigation/Top Bar & Drawer",
  component: TopBarAndDrawerStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const TopBarAndDrawer = {};
