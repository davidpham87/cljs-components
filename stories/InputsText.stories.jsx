import React from "react";
import {
  TextareaStory,
  TextareaVariantsStory,
  TextFieldPolicyStory,
  TextFieldReframeStory,
  TextFieldSkinsStory,
  TextFieldStory,
  TextFieldTypesStory,
  TextInputStory,
  TextInputVariantsStory,
} from "../target/storybook-cljs/stories.js";

export default {
  title: "Inputs/Text Inputs",
  component: TextFieldStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const BareTextInput = {
  render: (args) => <TextInputStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: `Minimal IME-safe \`<input>\` in controlled or Re-frame mode.

\`\`\`clojure
[ui/text-input
 {:input/id "my-input"
  :input/placeholder "Type text safely..."
  :skin :tailwind-md3}]
\`\`\``,
      },
    },
  },
};

export const EmailFieldValidation = {
  args: { variant: "email" },
  parameters: {
    docs: {
      description: {
        story: `Email \`text-field\` with prefix, required marker, counter,
and custom \`:input/validate\` checked on blur.

\`\`\`clojure
[ui/text-field
 {:input/id "email"
  :input/type :email
  :input/label "Email address"
  :input/prefix "@"
  :input/required? true
  :input/max-length 80
  :input/show-counter? true
  :input/validate-on :blur
  :input/validate email-validator
  :skin :tailwind-md3}]
\`\`\``,
      },
    },
  },
};

export const PasswordField = {
  args: { variant: "password" },
  parameters: {
    docs: {
      description: {
        story: `Password field with built-in accessible Show/Hide toggle.

\`\`\`clojure
[ui/text-field
 {:input/id "pw"
  :input/type :password
  :input/label "Password"
  :input/value "s3cr3t!"
  :input/clearable? true
  :skin :tailwind-md3}]
\`\`\``,
      },
    },
  },
};

export const NumericDraftField = {
  args: { variant: "number" },
  parameters: {
    docs: {
      description: {
        story: `Preserves mid-edit numeric drafts like \`"-"\` or \`"3."\`
by separating \`:input/draft\` from parsed \`:input/value\`.

\`\`\`clojure
[ui/text-field
 {:input/id "temp"
  :input/type :number
  :input/label "Temperature"
  :input/suffix "C"
  :input/value 21.5
  :skin :tailwind-md3}]
\`\`\``,
      },
    },
  },
};

export const TextareaAutoGrow = {
  render: (args) => <TextareaStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: `Multiline IME-safe \`textarea\` committing on \`Enter\`
(use \`Shift+Enter\` for newlines).

\`\`\`clojure
[ui/textarea
 {:input/id "note"
  :input/rows 3
  :input/auto-grow? true
  :input/commit-on #{:enter}
  :on-commit #(swap! state assoc :note %)
  :skin :tailwind-md3}]
\`\`\``,
      },
    },
  },
};

export const SkinParityComparison = {
  render: (args) => <TextFieldSkinsStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: `Identical \`text-field\` behavior and ARIA across
\`:tailwind-md3\`, \`:semantic-css\`, and \`:unstyled\`.

\`\`\`clojure
(for [skin [:tailwind-md3 :semantic-css :unstyled]]
  [ui/text-field {:input/id (str "id-" (name skin))
                  :input/label (str "Skin: " (name skin))
                  :skin skin}])
\`\`\``,
      },
    },
  },
};

export const TextInputStates = {
  render: (args) => <TextInputVariantsStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: `Shows bare, disabled, read-only, invalid, and controlled
\`text-input\` states alongside \`text-field\` prefix/suffix/clearable.

\`\`\`clojure
[ui/text-input
 {:input/id "ctrl"
  :input/value @value-atom
  :on-change #(reset! value-atom %)
  :skin :tailwind-md3}]
\`\`\``,
      },
    },
  },
};

export const TextFieldAllTypes = {
  render: (args) => <TextFieldTypesStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: `Covers every \`ti/InputType\` value: \`:text\`, \`:search\`,
\`:email\`, \`:url\`, \`:password\`, \`:number\`, plus initial error state.
Note: \`:tel\` and \`:date\` are not in \`ti/InputType\`.

\`\`\`clojure
[ui/text-field
 {:input/id "search"
  :input/type :search
  :input/clearable? true
  :input/clear-on-escape? true
  :skin :tailwind-md3}]
\`\`\``,
      },
    },
  },
};

export const TextFieldReframeSlice = {
  render: (args) => <TextFieldReframeStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: `Re-frame mode stores state under
\`[:cljs-components/state :text-input rf-id]\`.

\`\`\`clojure
(require '[cljs-components.rf.text-input :as rf-in])

[ui/text-field
 {:rf/id :my-app/email
  :input/id "rf-email"
  :input/type :email
  :input/label "Email"
  :input/validate email-validator
  :skin :tailwind-md3}]

@(rf/subscribe [::rf-in/draft :my-app/email])
(rf/dispatch [::rf-in/reset :my-app/email "ada@lovelace.org" props])
\`\`\``,
      },
    },
  },
};

export const CommitAndValidatePolicies = {
  render: (args) => <TextFieldPolicyStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: `Interactive matrix of \`:input/commit-on\`,
\`:input/validate-on\`, and \`:input/debounce-ms\` with a live commit log.

\`\`\`clojure
[ui/text-field
 {:input/id "debounced"
  :input/label "Search"
  :input/commit-on #{:change}
  :input/debounce-ms 400
  :input/validate-on :change
  :on-commit #(rf/dispatch [:search %])}]
\`\`\``,
      },
    },
  },
};

export const TextareaVariants = {
  render: (args) => <TextareaVariantsStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: `Shows auto-grow + \`:enter\`, \`:mod-enter\` commit,
max-length external counter, disabled/read-only, and invalid states.

\`\`\`clojure
[ui/textarea
 {:input/id "cmd"
  :input/rows 3
  :input/commit-on #{:mod-enter}
  :on-commit #(submit! %)
  :skin :tailwind-md3}]
\`\`\``,
      },
    },
  },
};
