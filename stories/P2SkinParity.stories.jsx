import React from "react";
import {
  P2DataSkinParityStory,
  P2UxSkinParityStory,
} from "../target/storybook-cljs/stories.js";

const doc = (text) => ({ docs: { description: { story: text } } });

const dataParityDoc = [
  "Side-by-side `:tailwind-md3`, `:semantic-css`, and `:unstyled` parity",
  "for P2 data & content (`stat-kpi`, `diff-viewer`, `markdown-view`).",
  "",
  "```clojure",
  "(for [sk [:tailwind-md3 :semantic-css :unstyled]]",
  "  [kpi/stat-kpi {:skin sk :stat/label \"Total\" :stat/value \"73\"}])",
  "```",
].join("\n");

const uxParityDoc = [
  "Side-by-side `:tailwind-md3`, `:semantic-css`, and `:unstyled` parity",
  "for P2 UX (`toolbar`, resizable `split-view`).",
  "",
  "```clojure",
  "(for [sk [:tailwind-md3 :semantic-css :unstyled]]",
  "  [tb/toolbar {:skin sk :toolbar/items items}])",
  "```",
].join("\n");

export default {
  title: "P2/Skin Parity",
  component: P2DataSkinParityStory,
};

export const DataSkinParity = {
  parameters: doc(dataParityDoc),
};

export const UxSkinParity = {
  render: (args) => <P2UxSkinParityStory {...args} />,
  parameters: doc(uxParityDoc),
};
