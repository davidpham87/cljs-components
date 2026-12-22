import React from "react";
import { FullscreenOverlayStory } from "../target/storybook-cljs/stories.js";

export default {
  title: "Layout/Fullscreen Overlay",
  component: FullscreenOverlayStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const FullscreenOverlay = {};
