import React from "react";
import {
  ComboboxStory,
  DropdownMenuStory,
  PopoverStory,
  ToastStory,
  TooltipStory,
  TabAndSyntaxUpgradesStory,
} from "../target/storybook-cljs/stories.js";

const doc = (text) => ({ docs: { description: { story: text } } });

const popoverDoc = [
  "Native `popover=\"auto\"` light-dismiss with fallback pointerdown listener,",
  "placements (`:top`, `:bottom`, `:start`, `:end`), and Esc focus restore.",
  "",
  "```clojure",
  "(require '[cljs-components.ui.popover :as pop])",
  "",
  "[pop/popover {:popover/id \"info\" :popover/placement :bottom",
  "              :popover/trigger \"Open\" :skin :tailwind-md3}",
  " \"Popover content\"]",
  "```",
].join("\n");

const menuDoc = [
  "Dropdown menu composing `headless.roving` with separators, shortcuts,",
  "disabled items, and prefix typeahead.",
  "",
  "```clojure",
  "(require '[cljs-components.ui.menu :as menu])",
  "",
  "[menu/dropdown-menu {:menu/trigger \"Actions\" :menu/items items",
  "                     :on-select (fn [id item] (handle id))}]",
  "```",
].join("\n");

const tooltipDoc = [
  "WCAG 1.4.13 hoverable, focus-triggered, Escape-dismissible tooltip.",
  "",
  "```clojure",
  "(require '[cljs-components.ui.tooltip :as tip])",
  "",
  "[tip/tooltip {:tooltip/placement :top :tooltip/content \"Hint\"",
  "              :tooltip/open-delay-ms 120}",
  " [btn/button \"Hover me\"]]",
  "```",
].join("\n");

const toastDoc = [
  "Bounded FIFO toast viewport backed by `cljs-components.rf.toast`.",
  "Supports `:info`, `:success`, `:warning`, `:danger`, and undo actions.",
  "",
  "```clojure",
  "(rf/dispatch [::rf-toast/push :app-toasts",
  "              {:toast/id \"t1\" :toast/tone :info",
  "               :toast/title \"Removed\" :toast/action-label \"Undo\"}])",
  "[toast/toast-viewport {:rf/id :app-toasts :toast/max-toasts 4}]",
  "```",
].join("\n");

const comboboxDoc = [
  "IME-safe combobox composing `text-input` + `roving` with `:strict` and",
  "`:free-solo` selection modes.",
  "",
  "```clojure",
  "(require '[cljs-components.ui.combobox :as combo])",
  "",
  "[combo/combobox {:combobox/label \"Runtime\"",
  "                 :combobox/selection-mode :strict",
  "                 :combobox/clearable? true",
  "                 :combobox/options opts",
  "                 :combobox/value @val :on-select #(reset! val %)}]",
  "```",
].join("\n");

const tabSyntaxDoc = [
  "Utility upgrades: `confirm-dialog` (`alertdialog`), closable/addable",
  "`tabs`, and `code-pre` dialects (`:yaml`, `:html`, `:markdown`,",
  "`:latex`, EDN `##Inf`/`##-Inf`/`##NaN`).",
  "",
  "```clojure",
  "[dlg/confirm-dialog {:dialog/open? @open? :dialog/title \"Delete?\"",
  "                     :confirm/tone :danger :on-confirm delete!}]",
  "[tabs/tabs {:tabs/items (map #(assoc % :tab/on-close close!) items)",
  "            :on-add add!}]",
  "[code/code-pre {:code/format :yaml :code/text yaml-str}]",
  "```",
].join("\n");

export default {
  title: "Overlays/Menus & Popovers",
  component: PopoverStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const Popover = {
  parameters: doc(popoverDoc),
};

export const DropdownMenu = {
  render: (args) => <DropdownMenuStory {...args} />,
  parameters: doc(menuDoc),
};

export const Tooltip = {
  render: (args) => <TooltipStory {...args} />,
  parameters: doc(tooltipDoc),
};

export const ToastViewport = {
  render: (args) => <ToastStory {...args} />,
  parameters: doc(toastDoc),
};

export const Combobox = {
  render: (args) => <ComboboxStory {...args} />,
  parameters: doc(comboboxDoc),
};

export const TabAndSyntaxUpgrades = {
  render: (args) => <TabAndSyntaxUpgradesStory {...args} />,
  parameters: doc(tabSyntaxDoc),
};
