import React from "react";
import {
  SidebarStory,
  SidebarWorkspaceStory,
} from "../target/storybook-cljs/stories.js";

export default {
  title: "Navigation/Sidebar",
  component: SidebarStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const Sidebar = {
  parameters: {
    docs: {
      description: {
        story: [
          "Router-agnostic sidebar with :nav/badge, :nav/href, disabled.",
          "Note: icons, groups, and nested items are not in ui/sidebar.",
          "```clojure",
          "[sb-ui/sidebar",
          " {:nav/aria-label \"Docs\" :nav/items items",
          "  :nav/active-id @active :on-select #(reset! active %)",
          "  :skin :tailwind-md3}]",
          "```",
        ].join("\n"),
      },
    },
  },
};

export const SidebarWorkspaceAndParity = {
  render: (args) => <SidebarWorkspaceStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: [
          "Re-frame :rf/id ordered sidebar paired with content pane",
          "plus 3-skin parity comparison:",
          "```clojure",
          "[sb-ui/sidebar",
          " {:rf/id :docs-nav :nav/ordered? true :nav/items items}]",
          "```",
        ].join("\n"),
      },
    },
  },
};
