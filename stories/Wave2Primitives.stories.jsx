import React from "react";
import {
  AlertsAndProgressStory,
  ButtonsAndBadgesStory,
  CardsAndCollapsibleStory,
  DataDisplayAndCodeStory,
  SelectAndFormStory,
  SortableTableStory,
  Wave2SkinParityStory,
} from "../target/storybook-cljs/stories.js";

export default {
  title: "Primitives/Wave 2 Core",
  component: ButtonsAndBadgesStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const ButtonsAndBadges = {};

export const SelectAndForm = {
  render: (args) => <SelectAndFormStory {...args} />,
};

export const AlertsAndProgress = {
  render: (args) => <AlertsAndProgressStory {...args} />,
};

export const CardsAndCollapsible = {
  render: (args) => <CardsAndCollapsibleStory {...args} />,
};

export const SortableTable = {
  render: (args) => <SortableTableStory {...args} />,
};

export const DataDisplayAndCode = {
  render: (args) => <DataDisplayAndCodeStory {...args} />,
};

export const Wave2SkinParity = {
  render: (args) => <Wave2SkinParityStory {...args} />,
};
