(ns cljs-components.storybook.wave1
  "Wave 1 Storybook exports showcasing the unified text input family."
  (:require [cljs-components.headless.syntax :as syntax]
            [cljs-components.rf.text-input :as rf-in]
            [cljs-components.storybook.bridge :as bridge]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.code-input :as code-ui]
            [cljs-components.ui.text-input :as ui]
            [clojure.string :as str]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- email-validator
  [val _raw]
  (when (and (not (str/blank? val))
             (not (re-matches #"^[^@\s]+@[^@\s]+\.[^@\s]+$" val)))
    {:error/code :invalid-email
     :error/message "Enter an email in the format you@example.com."}))

(defn- non-empty-url?
  [val _raw]
  (when (and (not (str/blank? val))
             (not (re-matches #"^https?://\S+$" val)))
    {:error/code :invalid-url
     :error/message "Start with http:// or https://."}))

(def ^:private grid-style
  {:display "grid"
   :gridTemplateColumns "repeat(auto-fit, minmax(240px, 1fr))"
   :gap "16px"})

(def ^:private col-style
  {:display "flex" :flexDirection "column" :gap "8px"})

(def ^:private note-style
  {:margin 0 :fontSize "12px" :color "var(--cc-text-secondary)"})

(def ^:private btn-style
  {:alignSelf "flex-start" :fontSize "11px" :padding "4px 10px"
   :borderRadius "9999px" :border "1px solid var(--cc-border)"
   :backgroundColor "var(--cc-surface)" :cursor "pointer"
   :color "var(--cc-text-primary)"})

(defn- label-box
  [title body]
  [:div {:style col-style}
   [:strong {:style {:fontSize "12px" :color "var(--cc-text-accent)"}} title]
   body])

(defn- seed-invalid!
  [rf-id props]
  (rf/dispatch-sync [::rf-in/init rf-id props])
  (rf/dispatch-sync [::rf-in/blur rf-id props]))

;; --- Custom lossless syntax dialect (:sb-ini) ---

(def ^:private ini-re
  (re-pattern
   (str "(?:[;#][^\\n]*)|(?:\\[[^\\]\\n]+\\])|(?:\"(?:\\\\.|[^\"\\\\])*\")|"
        "(?:[A-Za-z_][A-Za-z0-9_.-]*(?=\\s*=))|=|"
        "(?:-?\\d+(?:\\.\\d+)?)|\\b(?:true|false)\\b|"
        "[A-Za-z_][A-Za-z0-9_.-]*|\\s+|[\\s\\S]")))

(defn- classify-ini
  [chunks idx s]
  (let [next-tok (some #(when-not (str/blank? %) %)
                       (subvec chunks (inc idx)))]
    (cond
      (or (str/starts-with? s ";") (str/starts-with? s "#")) :comment
      (str/starts-with? s "[") :tag
      (str/starts-with? s "\"") :string
      (= s "=") :punctuation
      (#{"true" "false"} s) :boolean
      (str/blank? s) :whitespace
      (re-matches #"-?\d+(?:\.\d+)?" s) :number
      (and (re-matches #"[A-Za-z_][A-Za-z0-9_.-]*" s) (= "=" next-tok)) :key
      (re-matches #"[A-Za-z_][A-Za-z0-9_.-]*" s) :symbol
      :else :plain)))

(defmethod syntax/normalize-format :sb-ini [_] :sb-ini)

(defmethod syntax/tokenize-format :sb-ini
  [_ src]
  (let [text (or src "")]
    (if (empty? text)
      []
      (let [chunks (vec (re-seq ini-re text))]
        (vec (map-indexed
              (fn [i chunk]
                {:tok/type (classify-ini chunks i chunk)
                 :tok/text chunk})
              chunks))))))

;; --- Existing exports (preserved) ---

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
    [:div {:style col-style}
     [ui/textarea {:input/id "sb-ta" :input/rows 3
                   :input/auto-grow? true
                   :input/placeholder "Press Enter to commit (IME-safe)..."
                   :input/commit-on #{:enter}
                   :on-commit #(reset! committed %)
                   :skin (or skin :tailwind-md3)}]
     [:small {:style note-style}
      (str "Last committed: " (pr-str @committed))]]))

(def ^:private sample-edn
  (str "{:library :cljs-components\n"
       " :wave 1\n"
       " :ime-safe? true\n"
       " :note \"Pure data + open skins\"}"))

(defn- code-input-view
  [{:keys [skin]}]
  [code-ui/code-input
   {:input/id "sb-code"
    :input/aria-label "EDN code editor"
    :code/format :edn
    :input/value sample-edn
    :code/diagnostics []
    :skin (or skin :tailwind-md3)}])

(defn- skin-parity-view
  [_props]
  [:div {:style grid-style}
   (for [skin [:tailwind-md3 :semantic-css :unstyled]]
     ^{:key (name skin)}
     [ui/text-field {:input/id (str "sb-parity-" (name skin))
                     :input/label (str "Skin: :" (name skin))
                     :input/helper "Identical behavior & ARIA."
                     :input/value "ada@lovelace.org"
                     :input/clearable? true
                     :skin skin}])])

;; --- New Wave 1 variation showcases ---

(defn- controlled-input-card
  [skin]
  (r/with-let [ext-val (r/atom "initial")
               last-seen (r/atom "initial")]
    [label-box "Controlled :input/value + :on-change"
     [:div {:style col-style}
      [ui/text-input {:input/id "sb-ti-ctrl"
                      :input/aria-label "Controlled bare input"
                      :input/value @ext-val
                      :on-change #(do (reset! last-seen %) (reset! ext-val %))
                      :skin skin}]
      [:div {:style {:display "flex" :gap "8px" :alignItems "center"}}
       [:button {:type "button" :style btn-style
                 :on-click #(reset! ext-val "reset-from-parent")}
        "Set external"]
       [:button {:type "button" :style btn-style
                 :on-click #(reset! ext-val "")}
        "Clear"]]
      [:small {:style note-style}
       (str "value=" (pr-str @ext-val) " last=" (pr-str @last-seen))]]]))

(defn- invalid-bare-card
  [sk]
  (let [inv-props {:input/id "sb-ti-inv" :input/required? true
                   :input/aria-label "Invalid bare input"
                   :input/validate-on :blur :skin sk}]
    (r/with-let [_ (seed-invalid! :sb-wave1/inv-input inv-props)]
      (let [errs @(rf/subscribe [::rf-in/errors :sb-wave1/inv-input])]
        [label-box "Invalid (aria-invalid=true)"
         [:div {:style col-style}
          [ui/text-input (assoc inv-props :rf/id :sb-wave1/inv-input)]
          [:small {:style note-style}
           (str "No alert DOM; error: " (:error/message (first errs)))]]]))))

(def ^:private bare-input-specs
  [{:title "Bare"
    :props {:input/id "sb-ti-bare" :input/aria-label "Bare text input"
            :input/placeholder "Bare <input>"}}
   {:title "Disabled"
    :props {:input/id "sb-ti-dis" :input/aria-label "Disabled input"
            :input/disabled? true :input/value "Locked"}}
   {:title "Read-only"
    :props {:input/id "sb-ti-ro" :input/aria-label "Read-only input"
            :input/read-only? true :input/value "Copy only"}}])

(defn- text-input-variants-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [:div {:style grid-style}
     (for [{:keys [title props]} bare-input-specs]
       ^{:key title} [label-box title [ui/text-input (assoc props :skin sk)]])
     [invalid-bare-card sk]
     [controlled-input-card sk]
     [label-box "Prefix / Suffix / Clearable (text-field)"
      [ui/text-field {:input/id "sb-ti-affix" :skin sk :input/label "Handle"
                      :input/prefix "@" :input/suffix ".dev"
                      :input/value "rich" :input/clearable? true}]]]))

(defn- numeric-draft-card
  [skin]
  (let [rf-id :sb-wave1/num-draft
        props {:input/id "sb-tf-num" :input/type :number :rf/id rf-id
               :input/label "Numeric (:number)"
               :input/helper "Try '-', '3.', or '1e3'."
               :input/value 3.14 :input/suffix "rad"
               :input/validate-on :change :skin skin}
        draft @(rf/subscribe [::rf-in/draft rf-id])
        parsed @(rf/subscribe [::rf-in/value rf-id])]
    [:div {:style col-style}
     [ui/text-field props]
     [:small {:style note-style}
      (str "draft=" (pr-str draft) " parsed=" (pr-str parsed))]]))

(def ^:private all-type-specs
  [{:input/id "sb-tf-text" :input/type :text
    :input/label "Text (:text)" :input/value "Plain text"}
   {:input/id "sb-tf-search" :input/type :search :input/label "Search (:search)"
    :input/clearable? true :input/clear-on-escape? true
    :input/placeholder "Esc clears..."}
   {:input/id "sb-tf-email" :input/type :email :input/label "Email (:email)"
    :input/required? true :input/max-length 60 :input/show-counter? true
    :input/validate email-validator :input/validate-on :change}
   {:input/id "sb-tf-url" :input/type :url :input/label "URL (:url)"
    :input/placeholder "https://..." :input/validate non-empty-url?
    :input/validate-on :blur}
   {:input/id "sb-tf-pw" :input/type :password
    :input/label "Password (:password)" :input/value "hunter2"}])

(defn- text-field-types-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)
        err-props {:input/id "sb-tf-err" :input/type :email
                   :rf/id :sb-wave1/err-field
                   :input/label "Explicit error state"
                   :input/value "not-an-email" :input/validate email-validator
                   :input/validate-on :blur :input/required? true :skin sk}]
    (r/with-let [_ (seed-invalid! :sb-wave1/err-field err-props)]
      [:div {:style col-style}
       [:p {:style note-style}
        "All ti/InputType values (:tel and :date are NOT in InputType)."]
       [:div {:style grid-style}
        (for [spec all-type-specs]
          ^{:key (:input/id spec)} [ui/text-field (assoc spec :skin sk)])
        [numeric-draft-card sk]
        [ui/text-field err-props]]])))

(defn- reframe-actions
  [rf-id props]
  [:div {:style {:display "flex" :gap "8px"}}
   [:button {:type "button" :style btn-style
             :on-click #(rf/dispatch
                         [::rf-in/reset rf-id "ada@lovelace.org" props])}
    "Dispatch ::rf-in/reset"]
   [:button {:type "button" :style btn-style
             :on-click #(rf/dispatch [::rf-in/blur rf-id props])}
    "Dispatch ::rf-in/blur"]])

(defn- text-field-reframe-view
  [{:keys [skin]}]
  (let [rf-id :sb-wave1/rf-email
        props {:rf/id rf-id :input/id "sb-rf-email" :input/type :email
               :input/label "Re-frame backed email"
               :input/helper "Slice: [:cljs-components/state :text-input id]"
               :input/required? true :input/validate email-validator
               :input/validate-on :change :input/clearable? true
               :skin (or skin :tailwind-md3)}
        draft @(rf/subscribe [::rf-in/draft rf-id])
        val @(rf/subscribe [::rf-in/value rf-id])
        valid? @(rf/subscribe [::rf-in/valid? rf-id])
        errs @(rf/subscribe [::rf-in/errors rf-id])]
    [:div {:style col-style}
     [ui/text-field props]
     [reframe-actions rf-id props]
     [:pre {:style (merge note-style {:fontFamily "monospace"})}
      (pr-str {:draft draft :value val :valid? valid?
               :errors (mapv :error/code errs)})]]))

(def ^:private policy-specs
  [{:id "pol-change" :label ":commit-on #{:change}"
    :helper ":validate-on :change" :commit-on #{:change} :validate-on :change}
   {:id "pol-blur" :label ":commit-on #{:blur}"
    :helper ":validate-on :blur (tab away)"
    :commit-on #{:blur} :validate-on :blur}
   {:id "pol-enter" :label ":commit-on #{:enter}"
    :helper ":validate-on :touched (press Enter)"
    :commit-on #{:enter} :validate-on :touched}
   {:id "pol-deb" :label "Debounced (400ms)"
    :helper ":commit-on #{:change} :debounce-ms 400"
    :commit-on #{:change} :validate-on :change :debounce-ms 400}])

(defn- policy-row
  [log-atom skin {:keys [id label commit-on validate-on debounce-ms helper]}]
  [ui/text-field
   (cond-> {:input/id id :input/label label :input/helper helper
            :input/commit-on commit-on :input/validate-on validate-on
            :input/required? true :skin skin
            :on-commit #(swap! log-atom conj {:from id :value %})}
     debounce-ms (assoc :input/debounce-ms debounce-ms))])

(defn- text-field-policy-view
  [{:keys [skin]}]
  (r/with-let [log (r/atom [])]
    (let [sk (or skin :tailwind-md3)]
      [:div {:style col-style}
       [:div {:style grid-style}
        (for [p policy-specs] ^{:key (:id p)} [policy-row log sk p])]
       [:div {:style {:display "flex" :gap "8px" :alignItems "center"}}
        [:strong {:style {:fontSize "12px"}}
         (str "Commit log (" (count @log) ")")]
        [:button {:type "button" :style btn-style
                  :on-click #(reset! log [])} "Clear log"]]
       [:pre {:style (merge note-style {:fontFamily "monospace"
                                        :maxHeight "120px" :overflow "auto"})}
        (if (seq @log) (str/join "\n" (map pr-str (reverse @log))) "None")]])))

(defn- ta-commit-box
  [title id sk extra]
  (r/with-let [log (r/atom "")]
    [label-box title
     [:div {:style col-style}
      [ui/textarea (merge {:input/id id :input/rows 2 :skin sk
                           :on-commit #(reset! log %)}
                          extra)]
      [:small {:style note-style} (str "Committed: " (pr-str @log))]]]))

(defn- ta-counter-box
  [sk]
  (r/with-let [cnt-val (r/atom "Counted note")]
    [label-box "Max-length (40) + external counter"
     [:div {:style col-style}
      [ui/textarea {:input/id "sb-ta-max" :input/rows 2 :skin sk
                    :input/max-length 40 :input/value @cnt-val
                    :on-change #(reset! cnt-val %)}]
      [:small {:style note-style}
       (str (count @cnt-val) "/40 (textarea omits built-in counter)")]]]))

(defn- ta-invalid-card
  [sk]
  (let [inv-ta-props {:input/id "sb-ta-inv" :input/rows 2
                      :input/required? true :rf/id :sb-wave1/inv-ta :skin sk}]
    (r/with-let [_ (seed-invalid! :sb-wave1/inv-ta inv-ta-props)]
      [label-box "Invalid state (aria-invalid=true)"
       [:div {:style col-style}
        [ui/textarea inv-ta-props]
        [:small {:style note-style}
         "No :input/resize prop; resize is browser/CSS default."]]])))

(defn- textarea-variants-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [:div {:style grid-style}
     [ta-commit-box "Auto-grow + :enter (Shift+Enter newline)"
      "sb-ta-enter" sk {:input/auto-grow? true :input/commit-on #{:enter}}]
     [ta-commit-box ":mod-enter (Ctrl/Cmd+Enter commits)"
      "sb-ta-mod" sk {:input/rows 3 :input/commit-on #{:mod-enter}
                      :input/placeholder "Use Ctrl+Enter or Cmd+Enter"}]
     [ta-counter-box sk]
     [label-box "Disabled & Read-only"
      [:div {:style col-style}
       [ui/textarea {:input/id "sb-ta-dis" :input/rows 2 :skin sk
                     :input/disabled? true :input/value "Disabled note"}]
       [ui/textarea {:input/id "sb-ta-ro" :input/rows 2 :skin sk
                     :input/read-only? true :input/value "Read-only note"}]]]
     [ta-invalid-card sk]]))

;; --- Code input variants ---

(def ^:private sample-json
  (str "{\n  \"library\": \"cljs-components\",\n"
       "  \"dialects\": [\"edn\", \"json\", \"plain\"],\n"
       "  \"lossless\": true, \"count\": 42\n}"))

(def ^:private sample-ini
  (str "; Custom :sb-ini dialect registered via defmethod\n"
       "[database]\nhost = \"localhost\"\nport = 5432\ntls = true\n"))

(def ^:private sample-diagnostics
  [{:diag/line 2 :diag/severity :error
    :diag/message "error: Unmatched delimiter '}'"}
   {:diag/line 3 :diag/severity :warning
    :diag/message "warning: Unknown key :wvae"}
   {:diag/line 4 :diag/severity :info
    :diag/message "info: Consider trailing newline"}])

(defn- handle-demo-keydown
  [log ^js e]
  (let [k (.-key e)]
    (when (= "Tab" k)
      (.preventDefault e)
      (swap! log conj "Intercepted Tab (preventDefault)"))
    (when (and (= "Enter" k) (or (.-ctrlKey e) (.-metaKey e)))
      (.preventDefault e)
      (swap! log conj "Intercepted Mod+Enter"))))

(defn- keydown-intercept-view
  [skin]
  (r/with-let [log (r/atom [])]
    [:div {:style col-style}
     [code-ui/code-input
      {:input/id "sb-code-kd" :input/aria-label "Keydown intercept editor"
       :code/format :edn :skin skin
       :input/value "{:press \"Tab or Ctrl+Enter\"}" :code/diagnostics []
       :code/on-apply #(swap! log conj "Apply button clicked")
       :on-key-down #(handle-demo-keydown log %)}]
     [:small {:style note-style}
      (str "Events: " (if (seq @log) (str/join " | " @log) "none yet"))]]))

(defn- diag-code-view
  [sk]
  [:div {:style col-style}
   [:small {:style note-style}
    (str "Note: ui/code-input ignores :diag/severity and styles all "
         "items with :diag-item (danger color).")]
   [code-ui/code-input
    {:input/id "sb-code-diag" :input/aria-label "EDN with diagnostics"
     :code/format :edn :skin sk :code/diagnostics sample-diagnostics
     :input/value "{:library :cljs-components\n :wvae 1}\n :extra true"}]])

(defn- code-input-variants-view
  [{:keys [variant skin]}]
  (let [sk (or skin :tailwind-md3)]
    (case variant
      "edn-diagnostics" [diag-code-view sk]
      "json" [code-ui/code-input
              {:input/id "sb-code-json" :input/aria-label "JSON editor"
               :code/format :json :skin sk :code/diagnostics []
               :input/value sample-json}]
      "custom-dialect" [code-ui/code-input
                        {:input/id "sb-code-ini"
                         :input/aria-label "Custom INI editor"
                         :code/format :sb-ini :skin sk :code/diagnostics []
                         :input/value sample-ini}]
      "keydown-intercept" [keydown-intercept-view sk]
      [code-input-view {:skin sk}])))

(defn- code-input-skins-view
  [_props]
  [:div {:style grid-style}
   (for [sk [:tailwind-md3 :semantic-css :unstyled]]
     ^{:key (name sk)}
     [label-box (str "code-input :" (name sk))
      [code-ui/code-input
       {:input/id (str "sb-code-skin-" (name sk))
        :input/aria-label (str "Code editor " (name sk))
        :code/format :edn :code/diagnostics []
        :input/value "{:skin :parity\n :ok? true}"
        :skin sk}]])])

;; --- Exported React components ---

(def TextInputStory (bridge/reagent->react text-input-view))
(def TextFieldStory (bridge/reagent->react text-field-view))
(def TextareaStory (bridge/reagent->react textarea-view))
(def CodeInputStory (bridge/reagent->react code-input-view))
(def TextFieldSkinsStory (bridge/reagent->react skin-parity-view))
(def TextInputVariantsStory (bridge/reagent->react text-input-variants-view))
(def TextFieldTypesStory (bridge/reagent->react text-field-types-view))
(def TextFieldReframeStory (bridge/reagent->react text-field-reframe-view))
(def TextFieldPolicyStory (bridge/reagent->react text-field-policy-view))
(def TextareaVariantsStory (bridge/reagent->react textarea-variants-view))
(def CodeInputVariantsStory (bridge/reagent->react code-input-variants-view))
(def CodeInputSkinsStory (bridge/reagent->react code-input-skins-view))
