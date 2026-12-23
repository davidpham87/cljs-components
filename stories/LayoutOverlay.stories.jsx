import React from "react";
import {
  FullscreenOverlayStory,
  OverlayReframeStory,
  OverlaySkinParityStory,
} from "../target/storybook-cljs/stories.js";

const doc = (text) => ({ docs: { description: { story: text } } });

const ovUsage = [
  "Fullscreen stage overlay chrome (`:normal`, `:theater`, `:fullscreen`).",
  "Note: `fullscreen-overlay` renders toolbar/drawer chrome only; wrap",
  "your stage content beside it and add an `Escape` listener for exit.",
  "",
  "```clojure",
  "[ov/fullscreen-overlay",
  " {:rf/id :stage-ov",
  '  :overlay/id "stage-ov"',
  "  :overlay/stage-mode :normal",
  "  :overlay/controls-open? true",
  '  :overlay/title "Stage Controls"',
  "  :controls/specs specs",
  "  :controls/defaults defaults",
  "  :skin :tailwind-md3}]",
  "```",
].join("\n");

const rfUsage = [
  "External stage-mode buttons dispatching `[::rf-ov/set-stage-mode ...]`",
  "and live Re-frame slice inspection alongside `fullscreen-overlay`.",
].join("\n");

const parityUsage = [
  "All 3 skins rendered in `:normal` mode so cards stay inline without",
  "stacking `:theater` fixed overlays.",
].join("\n");

export default {
  title: "Layout/Fullscreen Overlay",
  component: FullscreenOverlayStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const FullscreenOverlay = {
  parameters: doc(ovUsage),
};

export const OverlayReframe = {
  render: (args) => <OverlayReframeStory {...args} />,
  parameters: doc(rfUsage),
};

export const OverlaySkinParity = {
  render: (args) => <OverlaySkinParityStory {...args} />,
  parameters: doc(parityUsage),
};
