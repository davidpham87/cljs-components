import React from "react";
import { IconsCatalogStory } from "../target/storybook-cljs/stories.js";

export default {
  title: "Foundation/Icons",
  component: IconsCatalogStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const IconsCatalog = {
  parameters: {
    docs: {
      description: {
        story: [
          "Standalone top-level `defn` icons with zero central registry:",
          "```clojure",
          "(require '[cljs-components.ui.icons :as icons])",
          "",
          ";; Decorative default (aria-hidden=true):",
          "[icons/search {:size 16 :skin :tailwind-md3}]",
          "",
          ";; Labeled standalone icon (role=img + aria-label):",
          "[icons/trash {:size 20 :aria-label \"Delete item\"}]",
          "```",
        ].join("\n"),
      },
    },
  },
};
