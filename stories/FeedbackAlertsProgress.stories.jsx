import React from "react";
import {
  AlertsAndProgressStory,
  Wave2SkinParityStory,
} from "../target/storybook-cljs/stories.js";

export default {
  title: "Feedback/Alerts & Progress",
  component: AlertsAndProgressStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const AlertsAndProgress = {};

export const FeedbackSkinParity = {
  render: (args) => <Wave2SkinParityStory {...args} />,
};
