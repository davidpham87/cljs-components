import React from "react";
import {
  ContextMenuStory,
  FormControllerStory,
  ResizableSplitViewStory,
  ScrollAreaStory,
  ToolbarStory,
} from "../target/storybook-cljs/stories.js";

const doc = (text) => ({ docs: { description: { story: text } } });

const contextMenuDoc = [
  "Right-click or `Shift+F10` viewport-clamped `context-menu` reusing",
  "`headless.menu` roving focus and typeahead.",
  "",
  "```clojure",
  "[cm/context-menu {:menu/items items :on-select #(handle %1 %2)}",
  " [:div \"Right-click target\"]]",
  "```",
].join("\n");

const toolbarDoc = [
  "WAI-ARIA roving-focus `toolbar` supporting separators, disabled items,",
  "pressed state, and RTL reversal via `:toolbar/dir :rtl`.",
  "",
  "```clojure",
  "[tb/toolbar {:toolbar/items items :toolbar/dir :rtl",
  "             :on-action (fn [id item] (run! id))}]",
  "```",
].join("\n");

const scrollAreaDoc = [
  "Focusable `scroll-area` exposing 4 directional overflow shadow slots",
  "driven by live `scroll-metrics`.",
  "",
  "```clojure",
  "[sa/scroll-area {:scroll/orientation :both :scroll/max-height \"200px\"",
  "                 :scroll/max-width \"420px\"} content]",
  "```",
].join("\n");

const formControllerDoc = [
  "Malli-validated `<form noValidate>` orchestrator with dirty tracking,",
  "touched validation, and `role=\"alert\"` error summary banner.",
  "",
  "```clojure",
  "[fc/form-controller {:form/schema schema :form/initial init-map",
  "                     :on-submit save!}",
  " (fn [{:keys [values errors set-field!]}] ...)]",
  "```",
].join("\n");

const resizableSplitDoc = [
  "Resizable `split-view` accretion (`:split/resizable? true`) with",
  "pointer-capture drag, double-click reset, and Arrow/Shift/Enter keys.",
  "",
  "```clojure",
  "[sv/split-view {:split/resizable? true :split/pct @pct",
  "                :split/min-pct 25 :split/max-pct 75",
  "                :on-pct-change #(reset! pct %)} left right]",
  "```",
].join("\n");

export default {
  title: "Interaction/Toolbar & Forms",
  component: ContextMenuStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const ContextMenu = {
  parameters: doc(contextMenuDoc),
};

export const Toolbar = {
  render: (args) => <ToolbarStory {...args} />,
  parameters: doc(toolbarDoc),
};

export const ScrollArea = {
  render: (args) => <ScrollAreaStory {...args} />,
  parameters: doc(scrollAreaDoc),
};

export const FormController = {
  render: (args) => <FormControllerStory {...args} />,
  parameters: doc(formControllerDoc),
};

export const ResizableSplitView = {
  render: (args) => <ResizableSplitViewStory {...args} />,
  parameters: doc(resizableSplitDoc),
};
