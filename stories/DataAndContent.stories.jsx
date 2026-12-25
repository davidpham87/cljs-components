import React from "react";
import {
  ChartShellStory,
  DiffViewerStory,
  MarkdownViewStory,
  StatKpiStory,
  VirtualListStory,
} from "../target/storybook-cljs/stories.js";

const doc = (text) => ({ docs: { description: { story: text } } });

const virtualListDoc = [
  "Windowed fixed-height `virtual-list` rendering 10,000 rows smoothly",
  "via passive scroll listener and overscan padding.",
  "",
  "```clojure",
  "[vl/virtual-list {:virtual-list/items items :virtual-list/height 288",
  "                  :virtual-list/row-height 36 :virtual-list/overscan 6",
  "                  :virtual-list/render-row render-fn}]",
  "```",
].join("\n");

const diffDoc = [
  "Bounded LCS line `diff-viewer` supporting `:unified` and `:split`",
  "side-by-side modes with added/removed summary badges.",
  "",
  "```clojure",
  "[diff/diff-viewer {:diff/title \"config.cljs\" :diff/mode :split",
  "                   :diff/old old-src :diff/new new-src}]",
  "```",
].join("\n");

const markdownDoc = [
  "Pure AST-to-Hiccup `markdown-view` with zero raw HTML injection,",
  "fenced code highlighting via `code-pre`, and `javascript:` blocking.",
  "",
  "```clojure",
  "[md/markdown-view {:markdown/text md-src :skin :tailwind-md3}]",
  "```",
].join("\n");

const statKpiDoc = [
  "Semantic KPI cards supporting `:up`, `:down`, and `:flat` delta trends.",
  "",
  "```clojure",
  "[kpi/stat-kpi {:stat/label \"Components\" :stat/value \"73\"",
  "               :stat/trend :up :stat/delta \"+9\"}]",
  "```",
].join("\n");

const chartShellDoc = [
  "Accessible `<figure>` chart container toggling cleanly between a",
  "visual chart and a structured fallback `<table>`.",
  "",
  "```clojure",
  "[kpi/chart-shell {:chart/title \"Growth\" :chart/table-toggle? true",
  "                  :chart/columns cols :chart/rows rows}",
  " [svg-chart]]",
  "```",
].join("\n");

export default {
  title: "Data Display/Virtual, Diff & KPI",
  component: VirtualListStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const VirtualList = {
  parameters: doc(virtualListDoc),
};

export const DiffViewer = {
  render: (args) => <DiffViewerStory {...args} />,
  parameters: doc(diffDoc),
};

export const MarkdownView = {
  render: (args) => <MarkdownViewStory {...args} />,
  parameters: doc(markdownDoc),
};

export const StatKpi = {
  render: (args) => <StatKpiStory {...args} />,
  parameters: doc(statKpiDoc),
};

export const ChartShell = {
  render: (args) => <ChartShellStory {...args} />,
  parameters: doc(chartShellDoc),
};
