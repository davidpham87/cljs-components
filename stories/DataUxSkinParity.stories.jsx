import React from "react";
import {
  DataContentSkinParityStory,
  InteractionSkinParityStory,
} from "../target/storybook-cljs/stories.js";

const doc = (text) => ({ docs: { description: { story: text } } });

const dataParityDoc = [
  "Side-by-side `:tailwind-md3`, `:semantic-css`, and `:unstyled` parity",
  "for data & content (`stat-kpi`, `diff-viewer`, `markdown-view`).",
  "",
  "```clojure",
  "(for [sk [:tailwind-md3 :semantic-css :unstyled]]",
  "  [kpi/stat-kpi {:skin sk :stat/label \"Total\" :stat/value \"73\"}])",
  "```",
].join("\n");

const uxParityDoc = [
  "Side-by-side `:tailwind-md3`, `:semantic-css`, and `:unstyled` parity",
  "for UX (`toolbar`, resizable `split-view`).",
  "",
  "```clojure",
  "(for [sk [:tailwind-md3 :semantic-css :unstyled]]",
  "  [tb/toolbar {:skin sk :toolbar/items items}])",
  "```",
].join("\n");

export default {
  title: "Data Display/Parity",
  component: DataContentSkinParityStory,
};

export const DataSkinParity = {
  parameters: doc(dataParityDoc),
};

export const UxSkinParity = {
  render: (args) => <InteractionSkinParityStory {...args} />,
  parameters: doc(uxParityDoc),
};
