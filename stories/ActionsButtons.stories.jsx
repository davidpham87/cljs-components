import React from "react";
import {
  ActionsSkinParityStory,
  BadgesShowcaseStory,
  ButtonsAndBadgesStory,
  ButtonsInteractiveStory,
  ButtonsVariantsSizesStory,
} from "../target/storybook-cljs/stories.js";

const buttonsDoc = [
  "Buttons support `:variant` (`:default`, `:primary`, `:tonal`, `:danger`,",
  "`:info`) and `:size` (`:xs`, `:sm`, `:md`). `:lg` is not in `src/`.",
  "`help-button` renders an `<a>` link and ignores `:disabled`.",
  "",
  "```clojure",
  "(require '[cljs-components.ui.button :as btn])",
  "",
  "[btn/button {:skin :tailwind-md3 :variant :primary :size :sm",
  "             :on-click #(swap! count inc)}",
  " \"Save\"]",
  "[btn/button-info {:skin :tailwind-md3} \"Info XS\"]",
  "[btn/help-button {:skin :tailwind-md3 :href \"https://example.com\"",
  "                  :aria-label \"Open docs\"}]",
  "```",
].join("\n");

const interactiveDoc = [
  "Toggle state via `:aria-pressed`, handle `:on-click`, and customize",
  "classes with `:slots` + `:slot-mode` (`:merge` or `:replace`).",
  "",
  "```clojure",
  "[btn/button {:skin :tailwind-md3 :aria-pressed @pinned?",
  "             :slot-mode :merge :slots {:root \"tracking-wide\"}}",
  " \"Pin\"]",
  "```",
].join("\n");

const badgesDoc = [
  "Badges support `:tone` (`:default`, `:info`, `:success`, `:warning`,",
  "`:danger`). No `:size` or `:variant` prop exists in `src/`.",
  "",
  "```clojure",
  "(require '[cljs-components.ui.badge :as badge])",
  "",
  "[badge/badge {:skin :tailwind-md3 :tone :success} \"Passing\"]",
  "```",
].join("\n");

const parityDoc = [
  "Side-by-side comparison across `:tailwind-md3`, `:semantic-css`,",
  "and `:unstyled` skins.",
].join("\n");

export default {
  title: "Actions/Buttons",
  component: ButtonsAndBadgesStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const ButtonsAndBadges = {
  parameters: { docs: { description: { story: buttonsDoc } } },
};

export const ButtonsVariantsAndSizes = {
  render: (args) => <ButtonsVariantsSizesStory {...args} />,
  parameters: { docs: { description: { story: buttonsDoc } } },
};

export const ButtonsInteractiveAndSlots = {
  render: (args) => <ButtonsInteractiveStory {...args} />,
  parameters: { docs: { description: { story: interactiveDoc } } },
};

export const BadgesShowcase = {
  render: (args) => <BadgesShowcaseStory {...args} />,
  parameters: { docs: { description: { story: badgesDoc } } },
};

export const ActionsSkinParity = {
  render: (args) => <ActionsSkinParityStory {...args} />,
  parameters: { docs: { description: { story: parityDoc } } },
};
