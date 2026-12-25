import React from "react";
import {
  ControlsPanelStory,
  ControlsReframeStory,
  ControlsStatesStory,
  SelectAndFormStory,
  ControlsSkinParityStory,
} from "../target/storybook-cljs/stories.js";

const doc = (text) => ({ docs: { description: { story: text } } });

const panelUsage = [
  "Controlled `controls-panel` with `h-ctrl/reset-params` & live EDN:",
  "",
  "```clojure",
  "[ctrl/controls-panel",
  ' {:controls/id "lab-ctrl"',
  "  :controls/specs specs",
  "  :controls/params (:controls/params @st)",
  "  :on-change-param #(swap! st h-ctrl/set-param %1 %2)",
  "  :on-reset #(swap! st h-ctrl/reset-params)",
  "  :skin :tailwind-md3}]",
  "```",
].join("\n");

const rfUsage = [
  "Isolated Re-frame slice stored under",
  "`[:cljs-components/state :controls id]`:",
  "",
  "```clojure",
  "[ctrl/controls-panel",
  " {:rf/id :my-panel",
  '  :controls/id "my-panel"',
  "  :controls/specs specs",
  "  :controls/defaults defaults",
  '  :controls/reset-label "Reset RF Slice"}]',
  "```",
].join("\n");

const statesUsage = [
  "Fractional step formatting (`0.5 Hz`), `:control/disabled?` flags,",
  "and `:control/helper` (rendered on `:text` controls):",
  "",
  "```clojure",
  '{:control/key :freq :control/type :range :control/label "Frequency"',
  ' :control/min 20 :control/max 2000 :control/step 0.5 :control/unit " Hz"}',
  "```",
].join("\n");

export default {
  title: "Inputs/Form & Controls",
  component: SelectAndFormStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const SelectAndForm = {
  parameters: doc("core `select` and `form/label` showcase."),
};

export const ControlsPanel = {
  render: (args) => <ControlsPanelStory {...args} />,
  parameters: doc(panelUsage),
};

export const ControlsReframe = {
  render: (args) => <ControlsReframeStory {...args} />,
  parameters: doc(rfUsage),
};

export const ControlsStates = {
  render: (args) => <ControlsStatesStory {...args} />,
  parameters: doc(statesUsage),
};

export const ControlsSkinParity = {
  render: (args) => <ControlsSkinParityStory {...args} />,
  parameters: doc("Side-by-side parity across all 3 built-in skins."),
};
