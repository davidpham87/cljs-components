import React from "react";
import {
  LayoutAndHeadersStory,
  ModalDialogStory,
  SidebarStory,
  SplitViewStory,
  TabsAndNavTabsStory,
  TopBarAndDrawerStory,
  Wave3SkinParityStory,
} from "../target/storybook-cljs/stories.js";

export default {
  title: "Layout & Navigation/Wave 3",
  component: LayoutAndHeadersStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const LayoutAndHeaders = {};

export const SplitView = {
  render: (args) => <SplitViewStory {...args} />,
};

export const TabsAndNavTabs = {
  render: (args) => <TabsAndNavTabsStory {...args} />,
};

export const Sidebar = {
  render: (args) => <SidebarStory {...args} />,
};

export const TopBarAndDrawer = {
  render: (args) => <TopBarAndDrawerStory {...args} />,
};

export const ModalDialog = {
  render: (args) => <ModalDialogStory {...args} />,
};

export const Wave3SkinParity = {
  render: (args) => <Wave3SkinParityStory {...args} />,
};
