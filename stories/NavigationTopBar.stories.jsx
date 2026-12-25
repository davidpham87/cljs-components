import React from "react";
import {
  TopBarAndDrawerStory,
  TopBarModesStory,
  TreeDrawerStory,
} from "../target/storybook-cljs/stories.js";

export default {
  title: "Navigation/Top Bar & Drawer",
  component: TopBarAndDrawerStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const TopBarAndDrawer = {
  parameters: {
    docs: {
      description: {
        story: [
          "Top bar + integrated and standalone native <dialog> drawer:",
          "```clojure",
          "[nav-ui/top-bar",
          " {:nav/id \"app-nav\" :nav/brand \"App\"",
          "  :nav/items items :nav/active-id @active",
          "  :nav/actions action-btn :on-select #(reset! active %)}]",
          "[nav-ui/nav-drawer",
          " {:state {:nav/id \"d\" :nav/drawer-open? @open?}",
          "  :items items :on-select sel :on-close #(reset! open? false)}]",
          "```",
        ].join("\n"),
      },
    },
  },
};

export const TopBarReframeAndParity = {
  render: (args) => <TopBarModesStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: [
          "Re-frame :rf/id top bar with external drawer dispatch",
          "plus 3-skin parity preview:",
          "```clojure",
          "(rf/dispatch [::rf-nav/set-drawer-open :app-nav true {}])",
          "[nav-ui/top-bar {:rf/id :app-nav :nav/items items}]",
          "```",
        ].join("\n"),
      },
    },
  },
};

export const TreeDrawerNavigation = {
  render: (args) => <TreeDrawerStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: [
          "Recursive `:nav/children` tree navigation inside the drawer:",
          "```clojure",
          "[nav-ui/nav-drawer",
          " {:state st :items tree-items",
          "  :nav/default-expanded #{:docs :guides}",
          "  :on-select #(reset! active %) :on-close close!}]",
          "```",
        ].join("\n"),
      },
    },
  },
};
