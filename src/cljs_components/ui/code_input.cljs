(ns cljs-components.ui.code-input
  "Overlay syntax-highlighted code input with gutter and diagnostics."
  (:require [cljs-components.headless.syntax :as syntax]
            [cljs-components.headless.text-input :as ti]
            [cljs-components.style.core :as style]
            [cljs-components.ui.text-input :as ui-in]
            [clojure.string :as str]
            [reagent.core :as r]))

(def ^:private token-color-vars
  {:keyword "var(--syntax-keyword)"
   :key "var(--syntax-key)"
   :string "var(--syntax-string)"
   :number "var(--syntax-number)"
   :boolean "var(--syntax-boolean)"
   :comment "var(--syntax-comment)"
   :tag "var(--syntax-tag)"
   :special "var(--syntax-tag)"
   :bracket "var(--syntax-bracket)"
   :punctuation "var(--syntax-comment)"
   :symbol "var(--cc-text-primary)"
   :whitespace "inherit"
   :plain "var(--cc-text-primary)"})

(defn- token-style
  [ttype]
  (let [col (get token-color-vars ttype "var(--cc-text-primary)")]
    (cond-> {:color col}
      (#{:keyword :key :boolean :special} ttype)
      (assoc :fontWeight "600"))))

(defn- highlight-layer
  [fmt text tokenizer slots]
  (let [src (or text "")
        tokens (if tokenizer (tokenizer src) (syntax/tokenize fmt src))
        trailing? (or (empty? src) (str/ends-with? src "\n"))]
    [:pre (style/slot-attrs slots :highlight {:aria-hidden "true"})
     (map-indexed
      (fn [idx {:tok/keys [type text]}]
        ^{:key idx}
        [:span {:data-token (name type) :style (token-style type)} text])
      tokens)
     (when trailing? [:span " "])]))

(defn- line-gutter
  [text slots]
  [:div (style/slot-attrs slots :gutter {:aria-hidden "true"})
   (for [n (range 1 (inc (syntax/line-count text)))]
     ^{:key n} [:div n])])

(defn- code-toolbar
  [fmt lines expanded? on-toggle on-apply apply-label toolbar-label slots]
  [:div (style/slot-attrs slots :toolbar
                          {:role "toolbar"
                           :aria-label (or toolbar-label
                                           "Code editor actions")})
   [:span (style/slot-attrs slots :format-label)
    (str (str/upper-case (name (or fmt :edn))) " · " lines " lines")]
   [:div (style/slot-attrs slots :actions)
    [:button (style/slot-attrs slots :action-btn nil
                               {:type "button"
                                :aria-pressed (boolean expanded?)
                                :on-click on-toggle})
     (if expanded? "Compact" "Expand")]
    (when on-apply
      [:button (style/slot-attrs slots :action-btn nil
                                 {:type "button" :on-click on-apply})
       (or apply-label "Apply")])]])

(defn- diagnostics-bar
  [diagnostics slots]
  (when (some? diagnostics)
    [:div (style/slot-attrs slots :diagnostics {:aria-live "polite"})
     (if (seq diagnostics)
       (for [[idx {:diag/keys [line severity message]}]
             (map-indexed vector diagnostics)]
         ^{:key idx}
         [:span (style/slot-attrs
                 slots :diag-item
                 {:data-severity (name (or severity :error))})
          (str (when line (str "L" line " ")) message)])
       [:span (style/slot-attrs slots :diag-ok) "OK: Valid"])]))

(defmulti render-code-engine
  "Open multimethod for code-input engines (default :overlay)."
  (fn [props]
    (or (:code/engine props) :overlay)))

(defn- overlay-editor-pane
  [fmt draft tokenizer slots wrap-style ta-attrs show-gutter?]
  [:div (style/slot-attrs slots :editor-wrap nil
                          (when wrap-style {:style wrap-style}))
   (when (not (false? show-gutter?)) [line-gutter draft slots])
   [:div (style/slot-attrs slots :layer-wrap)
    [highlight-layer fmt draft tokenizer slots]
    [:textarea ta-attrs]]])

(defn- overlay-ta-attrs
  [st props handlers slots s-state fmt]
  (let [aria-lbl (or (:input/aria-label props)
                     (str (str/upper-case (name fmt)) " code editor"))
        ta-extra {:spellCheck false :autoCorrect "off"
                  :autoCapitalize "none" :aria-label aria-lbl}]
    (ui-in/make-ctrl-attrs
     st props handlers (style/slot-attrs slots :input s-state) ta-extra)))

(defn- render-overlay-body
  [st handlers props exp?]
  (let [{:code/keys [format tokenizer show-gutter? diagnostics on-apply
                     apply-label toolbar-label]} props
        fmt (or format :edn)
        slots (style/resolve-slots props :code-input st)
        s-state (ti/build-slot-state st props)
        draft (:input/draft st)
        wrap-style (when-not @exp? {:maxHeight "16rem"})
        ta-attrs (overlay-ta-attrs st props handlers slots s-state fmt)]
    [:div (style/slot-attrs slots :root s-state)
     [code-toolbar fmt (syntax/line-count draft) @exp?
      #(swap! exp? not) on-apply apply-label toolbar-label slots]
     [overlay-editor-pane fmt draft tokenizer slots
      wrap-style ta-attrs show-gutter?]
     [diagnostics-bar diagnostics slots]]))

(defmethod render-code-engine :default
  [{:code/keys [expanded?] :as props}]
  (r/with-let [exp? (r/atom (if (some? expanded?) (boolean expanded?) true))]
    (let [code-props (assoc props :input/type :code)]
      (ui-in/with-input-controller
       code-props
       #(render-overlay-body %1 %2 code-props exp?)))))

(defn code-input
  "Renders an accessible syntax-highlighted code input."
  [props]
  [render-code-engine props])
