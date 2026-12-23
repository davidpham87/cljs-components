import React from "react";
import { DogfoodWorkbenchStory } from "../target/storybook-cljs/stories.js";

const doc = (text) => ({ docs: { description: { story: text } } });

const wbUsage = [
  "Cohesive Wave 0-4 mini workbench composing `top-bar`, `sidebar`,",
  "`split-view`, `tabs`, `controls-panel`, sortable `data-table`,",
  "`alert`, `badge`, `edn-inspector`, `code-pre`, `modal-dialog`,",
  "and `fullscreen-overlay`.",
  "",
  "```clojure",
  "[sv/split-view",
  ' {:split/id "wb" :split/ratio :1-1 :skin sk}',
  " [ctrl/controls-panel {:controls/params (:controls/params @st) ...}]",
  " [tabs/tabs {:tabs/items [{:tab/id :state :tab/content ...}]}]]",
  "```",
].join("\n");

export default {
  title: "Workbench/Live Playground",
  component: DogfoodWorkbenchStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const DogfoodWorkbench = {
  parameters: doc(wbUsage),
};
