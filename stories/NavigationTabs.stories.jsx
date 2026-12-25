import React from "react";
import {
  TabsAndNavTabsStory,
  TabsVariantsStory,
  NavigationSkinParityStory,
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

export const TabsAndNavTabs = {
  parameters: {
    docs: {
      description: {
        story: [
          "APG tabs (ArrowLeft/Right/Home/End skips disabled) + nav-tabs.",
          "Note: ui/tabs nav-tabs does not render :nav/badge.",
          "```clojure",
          "[tabs-ui/tabs",
          " {:tabs/id \"specs\" :tabs/items items :skin :tailwind-md3}]",
          "[tabs-ui/nav-tabs",
          " {:nav/items nav-items :nav/active-id @active",
          "  :on-select #(reset! active %)}]",
          "```",
        ].join("\n"),
      },
    },
  },
};

export const TabsControlledAndVertical = {
  render: (args) => <TabsVariantsStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: [
          "Controlled :tabs/active-id, :rf/id, :vertical, and :manual:",
          "Use :semantic-css to preview vertical column layout.",
          "```clojure",
          "[tabs-ui/tabs",
          " {:rf/id :v-tabs :tabs/orientation :vertical",
          "  :tabs/activation :manual :tabs/items items",
          "  :skin :semantic-css}]",
          "```",
        ].join("\n"),
      },
    },
  },
};

export const TabsSkinParity = {
  render: (args) => <NavigationSkinParityStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: [
          "All three built-in skins (:tailwind-md3, :semantic-css,",
          ":unstyled) rendered side by side.",
        ].join("\n"),
      },
    },
  },
};
