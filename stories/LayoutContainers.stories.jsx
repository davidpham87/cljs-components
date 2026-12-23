import React from "react";
import {
  LayoutAndHeadersStory,
  LayoutPrimitivesStory,
  ComposedMiniPageStory,
  LayoutSkinParityStory,
} from "../target/storybook-cljs/stories.js";

export default {
  title: "Layout/Containers & Headers",
  component: LayoutAndHeadersStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const LayoutAndHeaders = {
  parameters: {
    docs: {
      description: {
        story: [
          "Page header, section header, and framed tool-view:",
          "```clojure",
          "[layout/container {:skin :tailwind-md3}",
          "  [layout/page-header",
          "   {:skin :tailwind-md3 :title \"Workspace\"",
          "    :subtitle \"Composable layout primitives.\"",
          "    :actions [btn-ui/button {:variant :primary} \"New\"]}]",
          "  [layout/section {:skin :tailwind-md3}",
          "    [layout/section-header {:title \"Tool View\"}]",
          "    [layout/tool-view {:title \"Inspector\"} \"Body\"]]]",
          "```",
        ].join("\n"),
      },
    },
  },
};

export const LayoutPrimitives = {
  render: (args) => <LayoutPrimitivesStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: [
          "Pass :class, :slots, or :style for cols, gap, or wrap:",
          "```clojure",
          "[layout/page-container {:skin :tailwind-md3}",
          "  [layout/header [layout/section-header {:title \"Top\"}]]",
          "  [layout/main",
          "    [layout/grid {:style {:gridTemplateColumns \"1fr 1fr\"}}",
          "      [layout/flex-row a b]",
          "      [layout/flex-col c d]]]]",
          "```",
        ].join("\n"),
      },
    },
  },
};

export const ComposedMiniPage = {
  render: (args) => <ComposedMiniPageStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: [
          "Full mini page composing page-container, page-header,",
          "main, section, grid, tool-view, flex-row, and flex-col.",
        ].join("\n"),
      },
    },
  },
};

export const LayoutSkinParity = {
  render: (args) => <LayoutSkinParityStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: [
          "Side-by-side comparison of section-header, tool-view,",
          "and flex-row across :tailwind-md3, :semantic-css, :unstyled.",
        ].join("\n"),
      },
    },
  },
};
