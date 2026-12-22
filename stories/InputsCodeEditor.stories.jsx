import React from "react";
import { CodeInputStory } from "../target/storybook-cljs/stories.js";

export default {
  title: "Inputs/Code Editor",
  component: CodeInputStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const CodeInputEDN = {};
