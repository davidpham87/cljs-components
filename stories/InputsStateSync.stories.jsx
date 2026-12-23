import React from "react";
import {
  AsyncBufferDemoStory,
  StateSyncDemoStory,
  StateSyncPoliciesStory,
} from "../target/storybook-cljs/stories.js";

const doc = (text) => ({ docs: { description: { story: text } } });

const syncUsage = [
  "Compares Re-frame `:rf/id` mode (with `:rf/event` commits and IME",
  "reconcile guard) vs local controlled `:input/value` + `:on-commit`.",
  "Note: `:rf/sub` is not implemented in `src/`.",
  "",
  "```clojure",
  "[ui/text-field",
  " {:rf/id :sb-sync-rf",
  '  :input/id "sb-sync-rf-input"',
  '  :input/label "Synced Text Field"',
  "  :input/value @ext-val",
  "  :input/debounce-ms 400",
  "  :rf/event [:my-app/save-field]",
  "  :skin :tailwind-md3}]",
  "```",
].join("\n");

const policyUsage = [
  "Interactive `:input/commit-on` (`:change`, `:blur`, `:enter`) and",
  "`:input/validate-on` (`:change`, `:blur`, `:touched`, `:submit`) demo",
  "with live dirty/IME/debounce badges and commit log.",
].join("\n");

const bufferUsage = [
  "Pure `.cljc` bounded buffer (`cljs-components.util.async-buffer`)",
  "comparing `:drop-oldest`, `:drop-newest`, and `:coalesce-by-key`.",
  "",
  "```clojure",
  "(def b (buf/init-buffer {:max-size 3 :strategy :coalesce-by-key",
  "                         :key-fn :key}))",
  "(buf/push b {:key :alpha :seq 1})",
  "(buf/pop-batch b 2)",
  "```",
].join("\n");

export default {
  title: "Inputs/State Sync Demo",
  component: StateSyncDemoStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const StateSyncDemo = {
  parameters: doc(syncUsage),
};

export const StateSyncPolicies = {
  render: (args) => <StateSyncPoliciesStory {...args} />,
  parameters: doc(policyUsage),
};

export const AsyncBufferDemo = {
  render: (args) => <AsyncBufferDemoStory {...args} />,
  parameters: doc(bufferUsage),
};
