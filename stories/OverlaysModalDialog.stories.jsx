import React from "react";
import {
  ModalDialogStory,
  ModalDialogVariantsStory,
} from "../target/storybook-cljs/stories.js";

export default {
  title: "Overlays/Modal Dialog",
  component: ModalDialogStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const ModalDialog = {
  parameters: {
    docs: {
      description: {
        story: [
          "Native modal <dialog> via Re-frame :rf/id with returnValue:",
          "```clojure",
          "(rf/dispatch [::rf-dlg/open :confirm {}])",
          "[dlg-ui/modal-dialog",
          " {:rf/id :confirm :dialog/title \"Confirm\"",
          "  :dialog/closedby :any :dialog/footer form-footer}",
          " \"Press Esc or click outside to dismiss.\"]",
          "```",
        ].join("\n"),
      },
    },
  },
};

export const ModalDialogVariants = {
  render: (args) => <ModalDialogVariantsStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: [
          "Controlled :dialog/open?, :closedby (:any/:closerequest/:none),",
          "and validated form inside modal dialog (always showModal()).",
          "```clojure",
          "[dlg-ui/modal-dialog",
          " {:dialog/id \"edit\" :dialog/open? @open?",
          "  :dialog/closedby :closerequest",
          "  :on-close #(do (reset! open? false) (reset! rv %))}",
          " form-body]",
          "```",
        ].join("\n"),
      },
    },
  },
};
