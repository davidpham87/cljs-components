import React from "react";
import {
  DataDisplayAndCodeStory,
  EdnInspectorDepthStory,
  EdnInspectorStory,
  EdnInspectorStressStory,
  EdnInspectorTypesStory,
} from "../target/storybook-cljs/stories.js";

const doc = (text) => ({ docs: { description: { story: text } } });

const ednUsage = [
  "Bounded EDN snapshot reusing Wave 2 `code-pre`:",
  "",
  "```clojure",
  "[insp/edn-inspector",
  ' {:edn/title "Snapshot"',
  "  :edn/value my-data",
  "  :edn/max-items 8",
  "  :edn/preview-items 6",
  "  :edn/max-depth 5",
  "  :skin :tailwind-md3}]",
  "```",
].join("\n");

const depthUsage = [
  "Compare shallow (`:edn/max-depth 2`) vs deep (`:edn/max-depth 8`)",
  "truncation markers `{:edn/truncated true :edn/depth d}`.",
].join("\n");

const typesUsage = [
  "Renders keywords, strings, ints, floats, booleans, `nil`, symbols,",
  "sets, and empty collections via lossless syntax tokens.",
].join("\n");

const stressUsage = [
  "Large nested map/vector/set stress preview showing strict vs",
  "balanced `:edn/max-items` and `:edn/preview-items` caps.",
].join("\n");

export default {
  title: "Data Display/Code & EDN Inspector",
  component: DataDisplayAndCodeStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const DataDisplayAndCode = {
  parameters: doc("Wave 2 `kv-list` and `code-pre` showcase."),
};

export const EdnInspector = {
  render: (args) => <EdnInspectorStory {...args} />,
  parameters: doc(ednUsage),
};

export const EdnInspectorDepth = {
  render: (args) => <EdnInspectorDepthStory {...args} />,
  parameters: doc(depthUsage),
};

export const EdnInspectorTypes = {
  render: (args) => <EdnInspectorTypesStory {...args} />,
  parameters: doc(typesUsage),
};

export const EdnInspectorStress = {
  render: (args) => <EdnInspectorStressStory {...args} />,
  parameters: doc(stressUsage),
};
