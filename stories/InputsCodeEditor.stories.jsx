import React from "react";
import {
  CodeInputSkinsStory,
  CodeInputStory,
  CodeInputVariantsStory,
} from "../target/storybook-cljs/stories.js";

export default {
  title: "Inputs/Code Editor",
  component: CodeInputStory,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
  },
};

export const CodeInputEDN = {
  parameters: {
    docs: {
      description: {
        story: `Clean \`:edn\` editor with empty diagnostics (\`OK: Valid\`).
Aliases supported in \`syntax.cljc\`: \`:clojure\`, \`:clj\`, \`:cljs\`.

\`\`\`clojure
[code-ui/code-input
 {:input/id "edn-editor"
  :input/aria-label "EDN code editor"
  :code/format :edn
  :code/diagnostics []
  :input/value "{:ok? true}"
  :skin :tailwind-md3}]
\`\`\``,
      },
    },
  },
};

export const CodeInputDiagnostics = {
  render: (args) => (
    <CodeInputVariantsStory {...args} variant="edn-diagnostics" />
  ),
  parameters: {
    docs: {
      description: {
        story: `Displays inline \`:code/diagnostics\` entries below the editor.
Note: \`ui/code-input\` currently renders all entries with \`:diag-item\`
and ignores \`:diag/severity\`.

\`\`\`clojure
[code-ui/code-input
 {:input/id "diag-editor"
  :code/format :edn
  :code/diagnostics
  [{:diag/line 2 :diag/severity :error
    :diag/message "Unmatched delimiter '}'"}
   {:diag/line 3 :diag/severity :warning
    :diag/message "Unknown key :wvae"}]}]
\`\`\``,
      },
    },
  },
};

export const CodeInputJSON = {
  render: (args) => <CodeInputVariantsStory {...args} variant="json" />,
  parameters: {
    docs: {
      description: {
        story: `Built-in \`:json\` dialect (aliases: \`:json-ld\`,
\`:json-schema\`). Unknown formats fall back to \`:plain\`.

\`\`\`clojure
[code-ui/code-input
 {:input/id "json-editor"
  :input/aria-label "JSON editor"
  :code/format :json
  :code/diagnostics []
  :input/value "{\\"ok\\": true}"
  :skin :tailwind-md3}]
\`\`\``,
      },
    },
  },
};

export const CodeInputCustomDialect = {
  render: (args) => (
    <CodeInputVariantsStory {...args} variant="custom-dialect" />
  ),
  parameters: {
    docs: {
      description: {
        story: `Registers a lossless custom dialect (\`:sb-ini\`) via
\`syntax/normalize-format\` and \`syntax/tokenize-format\`.

\`\`\`clojure
(require '[cljs-components.headless.syntax :as syntax])

(defmethod syntax/normalize-format :sb-ini [_] :sb-ini)

(defmethod syntax/tokenize-format :sb-ini [_ src]
  (mapv (fn [chunk] {:tok/type (classify-ini chunk)
                     :tok/text chunk})
        (re-seq ini-re (or src ""))))
\`\`\``,
      },
    },
  },
};

export const CodeInputKeyDownIntercept = {
  render: (args) => (
    <CodeInputVariantsStory {...args} variant="keydown-intercept" />
  ),
  parameters: {
    docs: {
      description: {
        story: `Caller \`:on-key-down\` runs before internal handlers; calling
\`(.preventDefault e)\` suppresses the default Enter/Escape behavior.

\`\`\`clojure
[code-ui/code-input
 {:input/id "kd-editor"
  :code/format :edn
  :code/on-apply #(save! @code)
  :on-key-down (fn [^js e]
                 (when (= "Tab" (.-key e))
                   (.preventDefault e)
                   (insert-spaces!)))}]
\`\`\``,
      },
    },
  },
};

export const CodeInputSkinParity = {
  render: (args) => <CodeInputSkinsStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: `Side-by-side \`code-input\` comparison across
\`:tailwind-md3\`, \`:semantic-css\`, and \`:unstyled\`.

\`\`\`clojure
(for [skin [:tailwind-md3 :semantic-css :unstyled]]
  [code-ui/code-input
   {:input/id (str "code-" (name skin))
    :code/format :edn
    :skin skin}])
\`\`\``,
      },
    },
  },
};
