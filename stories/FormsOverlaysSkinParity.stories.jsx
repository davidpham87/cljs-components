import React from "react";
import {
  FormsSkinParityStory,
  OverlaysSkinParityStory,
} from "../target/storybook-cljs/stories.js";

const doc = (text) => ({ docs: { description: { story: text } } });

const formsParityDoc = [
  "Side-by-side `:tailwind-md3`, `:semantic-css`, and `:unstyled` parity",
  "for forms (`checkbox`, `radio-group`, `switch`, `pagination`,",
  "`file-upload`) and extracted gems (`spinner`, `copy-button`,",
  "`disclosure`).",
  "",
  "```clojure",
  "(for [sk [:tailwind-md3 :semantic-css :unstyled]]",
  "  [cb/checkbox {:skin sk :checkbox/label \"Enable\"",
  "                :checkbox/checked? true}])",
  "```",
].join("\n");

const overlaysParityDoc = [
  "Side-by-side `:tailwind-md3`, `:semantic-css`, and `:unstyled` parity",
  "for overlays (`popover`, `dropdown-menu`, `tooltip`, `combobox`,",
  "and `toast-item`).",
  "",
  "```clojure",
  "(for [sk [:tailwind-md3 :semantic-css :unstyled]]",
  "  [combo/combobox {:skin sk :combobox/options opts",
  "                   :combobox/default-value :clj}])",
  "```",
].join("\n");

export default {
  title: "Forms/Skin Parity",
  component: FormsSkinParityStory,
};

export const FormsSkinParity = {
  parameters: doc(formsParityDoc),
};

export const OverlaysSkinParity = {
  render: (args) => <OverlaysSkinParityStory {...args} />,
  parameters: doc(overlaysParityDoc),
};
