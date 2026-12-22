import React from "react";
import {
  TextareaStory,
  TextFieldSkinsStory,
  TextFieldStory,
  TextInputStory,
} from "../target/storybook-cljs/stories.js";

export default {
  title: "Inputs/Text Inputs",
  component: TextFieldStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const BareTextInput = {
  render: (args) => <TextInputStory {...args} />,
};

export const EmailFieldValidation = {
  args: { variant: "email" },
};

export const PasswordField = {
  args: { variant: "password" },
};

export const NumericDraftField = {
  args: { variant: "number" },
};

export const TextareaAutoGrow = {
  render: (args) => <TextareaStory {...args} />,
};

export const SkinParityComparison = {
  render: (args) => <TextFieldSkinsStory {...args} />,
};
