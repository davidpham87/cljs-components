import React from "react";
import {
  CommandPaletteStory,
  DatePickerStory,
  SheetStory,
  StepperStory,
  TreeViewStory,
} from "../target/storybook-cljs/stories.js";

const doc = (text) => ({ docs: { description: { story: text } } });

const commandDoc = [
  "Native `<dialog>` fuzzy-search command palette with optional `Mod+K`",
  "hotkey (`:command/hotkey? true`), grouping, and recent item boosts.",
  "",
  "```clojure",
  "[cmd/command-palette {:command/open? @open? :command/hotkey? true",
  "                      :command/items items :command/recent-ids [:run]",
  "                      :on-open-change #(reset! open? %)",
  "                      :on-select (fn [id item] (run! id))}]",
  "```",
].join("\n");

const datePickerDoc = [
  "Pure Gregorian `date-picker` (42-cell grid, `:single`/`:range`,",
  "`:week-start :mon`/`:sun`, min/max ISO bounds, leap-year safe).",
  "",
  "```clojure",
  "[dp/date-picker {:date-picker/inline? true :date-picker/mode :range",
  "                 :date-picker/week-start :mon",
  "                 :date-picker/min \"2028-02-01\"",
  "                 :date-picker/max \"2028-03-31\"",
  "                 :date-picker/value @rng :on-change #(reset! rng %)}]",
  "```",
].join("\n");

const treeDoc = [
  "Hierarchical WAI-ARIA `tree-view` with expand/collapse, selection,",
  "and Arrow/Home/End/`*` sibling expansion keyboard support.",
  "",
  "```clojure",
  "[tree/tree-view {:tree/nodes nodes",
  "                 :tree/default-expanded #{:src}",
  "                 :on-select #(reset! sel %)}]",
  "```",
].join("\n");

const stepperDoc = [
  "Linear and non-linear `stepper` wizard with Prev/Next controls,",
  "completed/current/error/upcoming statuses, and jump guards.",
  "",
  "```clojure",
  "[stp/stepper {:stepper/linear? true :stepper/show-actions? true",
  "              :stepper/steps steps :stepper/current-idx @idx",
  "              :on-change #(reset! idx %)}]",
  "```",
].join("\n");

const sheetDoc = [
  "Native `<dialog>` drawer sheet anchored to `:start`, `:end`, `:top`,",
  "or `:bottom` with Escape and outside-click light dismiss.",
  "",
  "```clojure",
  "[sheet/sheet {:sheet/side :end :sheet/open? @open?",
  "              :sheet/title \"Filters\"",
  "              :on-close #(reset! open? false)} body]",
  "```",
].join("\n");

export default {
  title: "Widgets/Command, Date & Tree",
  component: CommandPaletteStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const CommandPalette = {
  parameters: doc(commandDoc),
};

export const DatePicker = {
  render: (args) => <DatePickerStory {...args} />,
  parameters: doc(datePickerDoc),
};

export const TreeView = {
  render: (args) => <TreeViewStory {...args} />,
  parameters: doc(treeDoc),
};

export const Stepper = {
  render: (args) => <StepperStory {...args} />,
  parameters: doc(stepperDoc),
};

export const Sheet = {
  render: (args) => <SheetStory {...args} />,
  parameters: doc(sheetDoc),
};
