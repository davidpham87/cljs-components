import React from "react";
import { ButtonsAndBadgesStory } from "../target/storybook-cljs/stories.js";

export default {
  title: "Actions/Buttons",
  component: ButtonsAndBadgesStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const ButtonsAndBadges = {};
