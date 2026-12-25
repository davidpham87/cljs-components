import React from "react";
import {
  CheckboxesAndRadiosStory,
  FileUploadStory,
  LayoutAndUtilityGemsStory,
  LoadingAndEmptyGemsStory,
  PaginationStory,
  SwitchSettingsStory,
} from "../target/storybook-cljs/stories.js";

const doc = (text) => ({ docs: { description: { story: text } } });

const checkRadioDoc = [
  "Tri-state `checkbox` (sets DOM `.indeterminate` + `aria-checked=mixed`),",
  "`checkbox-group`, and roving-keyboard `radio-group`.",
  "",
  "```clojure",
  "(require '[cljs-components.ui.checkbox :as cb]",
  "         '[cljs-components.ui.radio-group :as rg])",
  "",
  "[cb/checkbox {:checkbox/id \"all\" :checkbox/label \"Select all\"",
  "              :checkbox/indeterminate? true :on-change handler}]",
  "[cb/checkbox-group {:checkbox-group/legend \"Channels\"",
  "                    :checkbox-group/options opts",
  "                    :checkbox-group/values @vals}]",
  "[rg/radio-group {:radio-group/legend \"Tier\"",
  "                 :radio-group/orientation :horizontal",
  "                 :radio-group/options opts :radio-group/value @v}]",
  "```",
].join("\n");

const switchDoc = [
  "WAI-ARIA `<button role='switch'>` settings toggles with descriptions.",
  "",
  "```clojure",
  "(require '[cljs-components.ui.switch :as sw])",
  "",
  "[sw/switch {:switch/id \"notifs\" :switch/label \"Notifications\"",
  "            :switch/description \"Notify on build finish\"",
  "            :switch/checked? @on? :on-change #(reset! on? %)}]",
  "```",
].join("\n");

const paginationDoc = [
  "Ellipsis-windowed pagination with clamping and optional item summary.",
  "",
  "```clojure",
  "(require '[cljs-components.ui.pagination :as pg])",
  "",
  "[pg/pagination {:pagination/page @p :pagination/page-size 10",
  "                :pagination/total-items 200",
  "                :pagination/sibling-count 1",
  "                :pagination/show-summary? true",
  "                :on-change #(reset! p %)}]",
  "```",
].join("\n");

const fileUploadDoc = [
  "Drag-and-drop & picker uploader with MIME accept and max-size checks.",
  "",
  "```clojure",
  "(require '[cljs-components.ui.file-upload :as fu])",
  "",
  "[fu/file-upload {:file-upload/accept \".pdf,.png,image/*\"",
  "                 :file-upload/max-size (* 2 1024 1024)",
  "                 :file-upload/multiple? true :file-upload/max-files 4",
  "                 :file-upload/files @files :on-change #(reset! files %)}]",
  "```",
].join("\n");

const loadingGemsDoc = [
  "Extracted gems: `icon-button`, `copy-button`, `spinner`, `skeleton`,",
  "and `empty-state`.",
  "",
  "```clojure",
  "[btn/icon-button {:aria-label \"Refresh\"} \"R\"]",
  "[btn/copy-button {:copy/text \"hello\" :label \"Copy\"}]",
  "[load/spinner {:size :md :tone :info :show-label? true}]",
  "[load/skeleton {:variant :line :lines 3}]",
  "[empty/empty-state {:empty/title \"No data\" :empty/actions cta}]",
  "```",
].join("\n");

const layoutGemsDoc = [
  "Extracted gems: `divider`, `skip-link`, `disclosure`, `theme-toggle`,",
  "`theme-select`, and keyed `portal-target` / `portal-to`.",
  "",
  "```clojure",
  "[layout/skip-link {:href \"#main\" :label \"Skip to main\"}]",
  "[layout/divider {:orientation :vertical}]",
  "[disc/disclosure {:disclosure/label \"Notes\"",
  "                  :disclosure/keep-mounted? true}",
  " \"Details\"]",
  "[ts/theme-toggle {:value @theme :on-change set-theme!}]",
  "[portal/portal-target {:portal/id :slot}]",
  "(portal/portal-to :slot [:strong \"Remote node\"])",
  "```",
].join("\n");

export default {
  title: "Forms/Selection & Utilities",
  component: CheckboxesAndRadiosStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const CheckboxesAndRadios = {
  parameters: doc(checkRadioDoc),
};

export const SwitchSettings = {
  render: (args) => <SwitchSettingsStory {...args} />,
  parameters: doc(switchDoc),
};

export const Pagination = {
  render: (args) => <PaginationStory {...args} />,
  parameters: doc(paginationDoc),
};

export const FileUpload = {
  render: (args) => <FileUploadStory {...args} />,
  parameters: doc(fileUploadDoc),
};

export const LoadingAndEmptyGems = {
  render: (args) => <LoadingAndEmptyGemsStory {...args} />,
  parameters: doc(loadingGemsDoc),
};

export const LayoutAndUtilityGems = {
  render: (args) => <LayoutAndUtilityGemsStory {...args} />,
  parameters: doc(layoutGemsDoc),
};
