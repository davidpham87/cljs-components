import React from "react";
import {
  CardsAndCollapsibleStory,
  SortableTableStory,
} from "../target/storybook-cljs/stories.js";

export default {
  title: "Data Display/Cards & Table",
  component: CardsAndCollapsibleStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const CardsAndCollapsible = {};

export const SortableTable = {
  render: (args) => <SortableTableStory {...args} />,
};
