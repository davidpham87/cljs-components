import React from "react";
import {
  TabsAndNavTabsStory,
  Wave3SkinParityStory,
} from "../target/storybook-cljs/stories.js";

export default {
  title: "Navigation/Tabs & Nav Tabs",
  component: TabsAndNavTabsStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const TabsAndNavTabs = {};

export const TabsSkinParity = {
  render: (args) => <Wave3SkinParityStory {...args} />,
};
