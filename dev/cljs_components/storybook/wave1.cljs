(ns cljs-components.storybook.wave1
  "Wave 1 Storybook exports showcasing the unified text input family."
  (:require [cljs-components.storybook.bridge :as bridge]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.code-input :as code-ui]
            [cljs-components.ui.text-input :as ui]
            [clojure.string :as str]
            [reagent.core :as r]))

(defn- email-validator
  [val _raw]
  (when (and (not (str/blank? val))
             (not (re-matches #"^[^@\s]+@[^@\s]+\.[^@\s]+$" val)))
    {:error/code :invalid-email
     :error/message "Enter an email in the format you@example.com."}))

(defn- text-input-view
  [props]
  [ui/text-input
   (merge {:input/id "sb-basic-input"
           :input/placeholder "Type text safely..."
           :skin :tailwind-md3}
          props)])

(def ^:private field-variants
  {"password" {:input/id "sb-pw" :input/type :password
               :input/label "Password"
               :input/helper "Toggle visibility anytime."
               :input/value "s3cr3t!"}
   "number" {:input/id "sb-num" :input/type :number
             :input/label "Temperature"
             :input/helper "Try typing '-' or '3.' mid-edit."
             :input/value 21.5 :input/suffix "C"}
   "email" {:input/id "sb-email" :input/type :email
            :input/label "Email address"
            :input/helper "Format: you@example.com"
            :input/required? true :input/prefix "@"
            :input/max-length 80 :input/show-counter? true}})

(defn- text-field-view
  [{:keys [variant skin]}]
  (let [v-key (get field-variants variant (get field-variants "email"))
        extra (when (not (#{"password" "number"} variant))
                {:input/validate email-validator})]
    [ui/text-field (merge {:skin (or skin :tailwind-md3)
                           :input/clearable? true
                           :input/validate-on :blur}
                          v-key extra)]))

(defn- textarea-view
  [{:keys [skin]}]
  (r/with-let [committed (r/atom "")]
    [:div {:style {:display "flex" :flexDirection "column" :gap "8px"}}
     [ui/textarea {:input/id "sb-ta"
                   :input/rows 3
                   :input/auto-grow? true
                   :input/placeholder "Press Enter to commit (IME-safe)..."
                   :input/commit-on #{:enter}
                   :on-commit #(reset! committed %)
                   :skin (or skin :tailwind-md3)}]
     [:small {:style {:color "var(--cc-text-secondary)"}}
      (str "Last committed: " (pr-str @committed))]]))

(defn- code-input-view
  [{:keys [skin]}]
  [code-ui/code-input
   {:input/id "sb-code"
    :code/format :edn
    :input/value (str "{:library :cljs-components\n"
                      " :wave 1\n"
                      " :ime-safe? true\n"
                      " :note \"Pure data + open skins\"}")
    :code/diagnostics []
    :skin (or skin :tailwind-md3)}])

(defn- skin-parity-view
  [_props]
  [:div {:style {:display "grid"
                 :gridTemplateColumns "repeat(auto-fit, minmax(220px, 1fr))"
                 :gap "16px"}}
   (for [skin [:tailwind-md3 :semantic-css :unstyled]]
     ^{:key (name skin)}
     [ui/text-field {:input/id (str "sb-parity-" (name skin))
                     :input/label (str "Skin: :" (name skin))
                     :input/helper "Identical behavior & ARIA."
                     :input/value "ada@lovelace.org"
                     :input/clearable? true
                     :skin skin}])])

(def TextInputStory (bridge/reagent->react text-input-view))
(def TextFieldStory (bridge/reagent->react text-field-view))
(def TextareaStory (bridge/reagent->react textarea-view))
(def CodeInputStory (bridge/reagent->react code-input-view))
(def TextFieldSkinsStory (bridge/reagent->react skin-parity-view))
