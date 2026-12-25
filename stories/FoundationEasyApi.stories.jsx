import React from "react";
import { EasyApiStory } from "../target/storybook-cljs/stories.js";

export default {
  title: "Foundation/Easy API",
  component: EasyApiStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const UnifiedChoicesAndState = {
  parameters: {
    docs: {
      description: {
        story: [
          "Define one `:choices` vector (`{:id :label :icon :children}`)",
          "and pass a single `:id` key to retrieve state from any widget:",
          "```clojure",
          "(require '[cljs-components.easy :as easy])",
          "(require '[cljs-components.rf.state :as rf-state])",
          "",
          "[easy/top-bar {:id :main-nav :choices choices}]",
          "[easy/select  {:id :section  :label \"Section\" :choices choices}]",
          "[easy/switch  {:id :live     :label \"Live\"}]",
          "",
          "@(rf/subscribe [::rf-state/value :main-nav])",
          "@(rf/subscribe [::rf-state/values [:main-nav :section :live]])",
          "```",
        ].join("\n"),
      },
    },
  },
};
