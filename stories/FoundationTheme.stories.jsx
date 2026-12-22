import React from "react";
import {
  SkinShowcase,
  ThemeShowcase,
} from "../target/storybook-cljs/stories.js";

export default {
  title: "Foundation/Theme & Skins",
  component: ThemeShowcase,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
    title: { control: "text" },
  },
};

export const ThemePalette = {
  args: { title: "Design Tokens & Palettes" },
};

export const SkinComparison = {
  render: (args) => <SkinShowcase {...args} />,
  args: { title: "Open Skin Parity" },
};
