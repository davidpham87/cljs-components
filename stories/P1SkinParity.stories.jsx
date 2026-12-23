import React from "react";
import {
  P1InputsSkinParityStory,
  P1WidgetsSkinParityStory,
} from "../target/storybook-cljs/stories.js";

const doc = (text) => ({ docs: { description: { story: text } } });

const inputsParityDoc = [
  "Side-by-side `:tailwind-md3`, `:semantic-css`, and `:unstyled` parity",
  "for P1 inputs & nav (`accordion`, `breadcrumb`, `avatar`, `slider`,",
  "`tag-input`, `toggle-group`, `inline-edit`).",
  "",
  "```clojure",
  "(for [sk [:tailwind-md3 :semantic-css :unstyled]]",
  "  [sl/slider {:skin sk :slider/label \"Gain\" :slider/default-value 40}])",
  "```",
].join("\n");

const widgetsParityDoc = [
  "Side-by-side `:tailwind-md3`, `:semantic-css`, and `:unstyled` parity",
  "for P1 widgets (`date-picker`, `tree-view`, `stepper`).",
  "",
  "```clojure",
  "(for [sk [:tailwind-md3 :semantic-css :unstyled]]",
  "  [stp/stepper {:skin sk :stepper/steps steps :stepper/default-idx 1}])",
  "```",
].join("\n");

export default {
  title: "P1/Skin Parity",
  component: P1InputsSkinParityStory,
};

export const InputsSkinParity = {
  parameters: doc(inputsParityDoc),
};

export const WidgetsSkinParity = {
  render: (args) => <P1WidgetsSkinParityStory {...args} />,
  parameters: doc(widgetsParityDoc),
};
