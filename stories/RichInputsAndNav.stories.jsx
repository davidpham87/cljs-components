import React from "react";
import {
  AccordionStory,
  BreadcrumbAndAvatarStory,
  InlineEditStory,
  SliderStory,
  TagInputStory,
  ToggleGroupStory,
} from "../target/storybook-cljs/stories.js";

const doc = (text) => ({ docs: { description: { story: text } } });

const accordionDoc = [
  "WAI-ARIA accordion composing `headless.roving` with single collapsible",
  "and `:accordion/multiple? true` modes.",
  "",
  "```clojure",
  "(require '[cljs-components.ui.accordion :as acc])",
  "",
  "[acc/accordion {:accordion/id \"faq\" :accordion/items items",
  "                :accordion/collapsible? true",
  "                :accordion/expanded @exp :on-change #(reset! exp %)}]",
  "```",
].join("\n");

const breadcrumbAvatarDoc = [
  "`breadcrumb` (`:breadcrumb/max-items` middle ellipsis) and `avatar`",
  "(initials fallback, sizes `:xs`-`:lg`, `:circle`/`:square`, statuses).",
  "",
  "```clojure",
  "[bc/breadcrumb {:breadcrumb/items items :breadcrumb/max-items 4}]",
  "[av/avatar {:avatar/name \"Rich Hickey\" :avatar/size :md",
  "            :avatar/status :online}]",
  "```",
].join("\n");

const sliderDoc = [
  "Single-thumb and dual-thumb `:slider/mode :range` slider with marks",
  "and custom `:slider/format-value`.",
  "",
  "```clojure",
  "[sl/slider {:slider/label \"Budget\" :slider/mode :range",
  "            :slider/min 0 :slider/max 100 :slider/step 5",
  "            :slider/value @rng :on-change #(reset! rng %)}]",
  "```",
].join("\n");

const tagInputDoc = [
  "Chip/tag input with dedupe, `:tag-input/max-tags`, suggestions, and",
  "Enter/comma/Backspace keyboard handling.",
  "",
  "```clojure",
  "[ti/tag-input {:tag-input/label \"Topics\" :tag-input/max-tags 5",
  "               :tag-input/suggestions suggestions",
  "               :tag-input/tags @tags :on-change #(reset! tags %)}]",
  "```",
].join("\n");

const toggleGroupDoc = [
  "Segmented `toggle-group` supporting `:single` radiogroup, `:multiple`",
  "pressed buttons, and RTL arrow reversal (`:toggle-group/dir :rtl`).",
  "",
  "```clojure",
  "[tg/toggle-group {:toggle-group/type :single :toggle-group/dir :rtl",
  "                  :toggle-group/options opts",
  "                  :toggle-group/value @v :on-change #(reset! v %)}]",
  "```",
].join("\n");

const inlineEditDoc = [
  "View/edit inline field reusing `headless.text-input` validation with",
  "Enter commit, Escape cancel, and trigger focus restoration.",
  "",
  "```clojure",
  "[ie/inline-edit {:inline-edit/value @title :input/required? true",
  "                 :on-commit #(reset! title %)}]",
  "```",
].join("\n");

export default {
  title: "Inputs/Rich Controls & Nav",
  component: AccordionStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const Accordion = {
  parameters: doc(accordionDoc),
};

export const BreadcrumbAndAvatar = {
  render: (args) => <BreadcrumbAndAvatarStory {...args} />,
  parameters: doc(breadcrumbAvatarDoc),
};

export const Slider = {
  render: (args) => <SliderStory {...args} />,
  parameters: doc(sliderDoc),
};

export const TagInput = {
  render: (args) => <TagInputStory {...args} />,
  parameters: doc(tagInputDoc),
};

export const ToggleGroup = {
  render: (args) => <ToggleGroupStory {...args} />,
  parameters: doc(toggleGroupDoc),
};

export const InlineEdit = {
  render: (args) => <InlineEditStory {...args} />,
  parameters: doc(inlineEditDoc),
};
