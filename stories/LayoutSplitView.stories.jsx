import React from "react";
import {
  SplitViewStory,
  SplitViewModesStory,
} from "../target/storybook-cljs/stories.js";

export default {
  title: "Layout/Split View",
  component: SplitViewStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const SplitView = {
  parameters: {
    docs: {
      description: {
        story: [
          "Ratios: :1-1, :1-2, :2-1, :1-3. Modes: :split, :left, :right.",
          "Switch skin to :semantic-css to see ratio & mode pane CSS.",
          "No vertical/stacked/collapsible mode exists in split_view.cljc.",
          "```clojure",
          "[sv-ui/split-view",
          " {:split/id \"editor-split\" :split/ratio :1-2",
          "  :split/left-label \"Editor\" :split/right-label \"Preview\"",
          "  :skin :semantic-css}",
          " left-pane right-pane]",
          "```",
        ].join("\n"),
      },
    },
  },
};

export const SplitViewReframeMode = {
  render: (args) => <SplitViewModesStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: [
          "External Re-frame control via ::rf-sv/set-desktop-mode:",
          "```clojure",
          "(rf/dispatch [::rf-sv/set-desktop-mode :my-split :left {}])",
          "[sv-ui/split-view {:rf/id :my-split :split/ratio :2-1}",
          "  query-pane results-pane]",
          "```",
        ].join("\n"),
      },
    },
  },
};
