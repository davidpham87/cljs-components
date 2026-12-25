import React from "react";
import {
  AlertsAndProgressStory,
  AlertsShowcaseStory,
  ProgressStatesStory,
  PrimitivesSkinParityStory,
} from "../target/storybook-cljs/stories.js";

const alertsDoc = [
  "All 4 tones: `:info` / `:success` emit `role=\"status\"`;",
  "`:warning` / `:danger` emit `role=\"alert\"`.",
  "Use `:alert/footer` or children for actions, `:slots` for compact padding.",
  "",
  "```clojure",
  "(require '[cljs-components.ui.alert :as alert])",
  "",
  "[alert/alert {:skin :tailwind-md3 :alert/tone :warning",
  "              :alert/title \"Unsaved draft\"",
  "              :alert/description \"Commit to persist.\"}]",
  "```",
].join("\n");

const progressDoc = [
  "Clamps `:progress/value` to `[0, :progress/max]` (`role=\"progressbar\"`).",
  "Note: indeterminate mode and custom `:aria-valuetext` are not in `src/`.",
  "",
  "```clojure",
  "(require '[cljs-components.ui.progress :as prog])",
  "",
  "[prog/progress-bar {:skin :tailwind-md3 :progress/label \"Uploading\"",
  "                    :progress/value 42 :progress/max 100",
  "                    :progress/show-pct? true}]",
  "```",
].join("\n");

const parityDoc = [
  "Skin parity across `:tailwind-md3`, `:semantic-css`, and `:unstyled`.",
  "Renders 12 `[data-slot=\"root\"]` nodes (badge, button, alert, progress).",
].join("\n");

export default {
  title: "Feedback/Alerts & Progress",
  component: AlertsAndProgressStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const AlertsAndProgress = {
  parameters: {
    docs: { description: { story: `${alertsDoc}\n\n${progressDoc}` } },
  },
};

export const AlertsAllTones = {
  render: (args) => <AlertsShowcaseStory {...args} />,
  parameters: { docs: { description: { story: alertsDoc } } },
};

export const ProgressStatesAndControls = {
  render: (args) => <ProgressStatesStory {...args} />,
  parameters: { docs: { description: { story: progressDoc } } },
};

export const FeedbackSkinParity = {
  render: (args) => <PrimitivesSkinParityStory {...args} />,
  parameters: { docs: { description: { story: parityDoc } } },
};
