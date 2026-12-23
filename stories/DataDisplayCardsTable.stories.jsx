import React from "react";
import {
  CardsAndCollapsibleStory,
  CardsShowcaseStory,
  CollapsibleModesStory,
  SortableTableStory,
  TableStatesStory,
} from "../target/storybook-cljs/stories.js";

const cardsDoc = [
  "`card` is a `:root` container; compose header, body, footer inside.",
  "Pass HTML attrs like `:role`, `:tab-index`, and `:on-click` if clickable.",
  "",
  "```clojure",
  "(require '[cljs-components.ui.card :as card])",
  "",
  "[card/card {:skin :tailwind-md3 :style {:padding \"16px\"}}",
  " \"Surface content\"]",
  "```",
].join("\n");

const collapsibleDoc = [
  "`collapsible-card` supports local, Controlled (`:card/expanded?` +",
  "`:on-toggle`), and Re-frame (`:rf/id`) modes.",
  "",
  "```clojure",
  "[card/collapsible-card {:skin :tailwind-md3 :card/id \"details\"",
  "                        :card/title \"Details\"",
  "                        :card/expanded? @open?",
  "                        :on-toggle #(reset! open? %)}",
  " [:p \"Panel body\"]]",
  "```",
].join("\n");

const tableDoc = [
  "Interactive sorting uses `headless.table/toggle-sort` and `sort-rows`.",
  "Custom cell `:col/render` receives the full `row` map.",
  "",
  "```clojure",
  "(require '[cljs-components.headless.table :as h-tbl]",
  "         '[cljs-components.ui.table :as tbl])",
  "",
  "[tbl/data-table {:skin :tailwind-md3 :table/columns cols",
  "                 :table/rows (h-tbl/sort-rows rows @sort col-map)",
  "                 :table/row-key-fn :id :table/sort-state @sort",
  "                 :on-sort #(swap! sort h-tbl/toggle-sort %)}]",
  "```",
].join("\n");

const statesDoc = [
  "Demonstrates Re-frame `:rf/id` mode, empty-state fallback pattern,",
  "and table parity across `:tailwind-md3`, `:semantic-css`, `:unstyled`.",
].join("\n");

export default {
  title: "Data Display/Cards & Table",
  component: CardsAndCollapsibleStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const CardsAndCollapsible = {
  parameters: {
    docs: { description: { story: `${cardsDoc}\n\n${collapsibleDoc}` } },
  },
};

export const CardsShowcase = {
  render: (args) => <CardsShowcaseStory {...args} />,
  parameters: { docs: { description: { story: cardsDoc } } },
};

export const CollapsibleCardModes = {
  render: (args) => <CollapsibleModesStory {...args} />,
  parameters: { docs: { description: { story: collapsibleDoc } } },
};

export const SortableTable = {
  render: (args) => <SortableTableStory {...args} />,
  parameters: { docs: { description: { story: tableDoc } } },
};

export const TableStatesAndSkins = {
  render: (args) => <TableStatesStory {...args} />,
  parameters: { docs: { description: { story: statesDoc } } },
};
