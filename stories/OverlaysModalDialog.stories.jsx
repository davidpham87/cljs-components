import React from "react";
import { ModalDialogStory } from "../target/storybook-cljs/stories.js";

export default {
  title: "Overlays/Modal Dialog",
  component: ModalDialogStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const ModalDialog = {};
