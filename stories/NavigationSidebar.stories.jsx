import React from "react";
import { SidebarStory } from "../target/storybook-cljs/stories.js";

export default {
  title: "Navigation/Sidebar",
  component: SidebarStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const Sidebar = {};
