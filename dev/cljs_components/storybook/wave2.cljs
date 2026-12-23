(ns cljs-components.storybook.wave2
  "Wave 2 Storybook showcase exports for core action, form, and display UI."
  (:require [cljs-components.headless.table :as h-tbl]
            [cljs-components.rf.card :as rf-card]
            [cljs-components.rf.select :as rf-sel]
            [cljs-components.rf.table :as rf-tbl]
            [cljs-components.storybook.bridge :as bridge]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.alert :as alert-ui]
            [cljs-components.ui.badge :as badge-ui]
            [cljs-components.ui.button :as btn-ui]
            [cljs-components.ui.card :as card-ui]
            [cljs-components.ui.code-view :as code-view]
            [cljs-components.ui.data-display :as dd]
            [cljs-components.ui.form :as form-ui]
            [cljs-components.ui.progress :as prog-ui]
            [cljs-components.ui.table :as table-ui]
            [clojure.string :as str]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(def ^:private all-skins [:tailwind-md3 :semantic-css :unstyled])
(def ^:private btn-variants [:default :primary :tonal :danger :info])
(def ^:private btn-sizes [:xs :sm :md])
(def ^:private badge-tones [:default :info :success :warning :danger])
(def ^:private alert-tones [:info :success :warning :danger])

(def ^:private skin-opts
  [{:option/value :tailwind-md3 :option/label "Tailwind MD3"}
   {:option/value :semantic-css :option/label "Semantic CSS"}
   {:option/value :unstyled :option/label "Unstyled"}
   {:option/value :legacy :option/label "Legacy (off)"
    :option/disabled? true}])

(def ^:private sample-cols
  [{:col/key :name :col/label "Component" :col/sortable? true}
   {:col/key :wave :col/label "Wave" :col/sortable? true}
   {:col/key :status :col/label "Status" :col/sortable? true}])

(def ^:private sample-rows
  [{:id 1 :name "text-field" :wave 1 :status "Ready"}
   {:id 2 :name "code-input" :wave 1 :status "Ready"}
   {:id 3 :name "data-table" :wave 2 :status "Ready"}
   {:id 4 :name "button" :wave 2 :status "Beta"}
   {:id 5 :name "progress-bar" :wave 2 :status "Draft"}])

(def ^:private tone-by-status
  {"Ready" :success "Beta" :warning "Draft" :info})

(def ^:private prog-presets
  [["Not started" 0 true] ["Uploading" 42 true] ["Indexing" 72 true]
   ["Complete" 100 true] ["Hidden percent" 65 false]])

(defn- vstack
  [gap & children]
  (into [:div {:style {:display "flex" :flexDirection "column"
                       :gap (str gap "px")}}]
        children))

(defn- hrow
  [& children]
  (into [:div {:style {:display "flex" :flexWrap "wrap"
                       :gap "8px" :alignItems "center"}}]
        children))

(defn- lbl
  [text]
  [:div {:style {:fontSize "11px" :fontWeight "700" :opacity "0.75"
                 :textTransform "uppercase" :letterSpacing "0.04em"}}
   text])

(defn- parity-grid
  [render-fn]
  [:div {:style {:display "grid" :gap "16px"
                 :gridTemplateColumns "repeat(auto-fit, minmax(220px, 1fr))"}}
   (for [sk all-skins]
     ^{:key (name sk)}
     [vstack 8 [lbl (str ":" (name sk))] (render-fn sk)])])

(defn- buttons-specials
  [sk]
  [hrow
   [btn-ui/button {:skin sk :disabled true} "Disabled"]
   [btn-ui/button {:skin sk :variant :tonal :aria-busy true} "Busy"]
   [btn-ui/button-info {:skin sk} "Info XS"]
   [btn-ui/help-button {:skin sk :href "https://w3.org/WAI/ARIA/apg/"
                        :title "WAI-ARIA APG"
                        :aria-label "Open WAI-ARIA APG docs"}]])

(defn- buttons-variants-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [vstack 12
     [lbl "Variants (default size :md)"]
     (into [hrow]
           (for [v btn-variants]
             ^{:key (name v)}
             [btn-ui/button {:skin sk :variant v} (name v)]))
     [lbl "Sizes (:xs, :sm, :md — no :lg in src)"]
     (into [hrow]
           (for [sz btn-sizes]
             ^{:key (name sz)}
             [btn-ui/button {:skin sk :variant :primary :size sz}
              (str ":" (name sz))]))
     [lbl "States, button-info & help-button (<a> link)"]
     [buttons-specials sk]]))

(defn- slot-override-row
  [sk]
  [hrow
   [btn-ui/button {:skin sk :variant :primary :slot-mode :merge
                   :slots {:root "cc-btn-merge-demo"}
                   :style {:letterSpacing "0.06em"}}
    "Merged :slots"]
   [btn-ui/button {:skin sk :slot-mode :replace
                   :slots {:root "cc-btn-replace-demo"}
                   :style {:padding "6px 12px" :border "2px dashed"}}
    "Replaced :slots"]])

(defn- buttons-interactive-view
  [{:keys [skin]}]
  (r/with-let [cnt (r/atom 0)
               pressed? (r/atom false)]
    (let [sk (or skin :tailwind-md3)]
      [vstack 12
       [lbl "Interactive counter & aria-pressed toggle"]
       [hrow
        [btn-ui/button {:skin sk :variant :primary :on-click #(swap! cnt inc)}
         (str "Clicks: " @cnt)]
        [btn-ui/button {:skin sk :variant :tonal :aria-pressed @pressed?
                        :on-click #(swap! pressed? not)}
         (if @pressed? "Pinned: ON" "Pinned: OFF")]
        [btn-ui/button {:skin sk :size :xs :on-click #(reset! cnt 0)}
         "Reset"]]
       [lbl "Slot overrides (:merge vs :replace)"]
       [slot-override-row sk]])))

(defn- badge-table-demo
  [sk]
  [table-ui/data-table
   {:skin sk :table/caption "Badge Usage"
    :table/columns [{:col/key :svc :col/label "Service"}
                    {:col/key :st :col/label "State"
                     :col/render (fn [{:keys [st tone]}]
                                   [badge-ui/badge {:skin sk :tone tone} st])}]
    :table/rows [{:id 1 :svc "API" :st "Healthy" :tone :success}
                 {:id 2 :svc "Queue" :st "Degraded" :tone :warning}]
    :table/row-key-fn :id}])

(defn- badges-showcase-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [vstack 12
     [lbl "All badge tones"]
     (into [hrow]
           (for [t badge-tones]
             ^{:key (name t)}
             [badge-ui/badge {:skin sk :tone t} (name t)]))
     [lbl "Badges inside header, button & table cell"]
     [card-ui/card {:skin sk :style {:padding "12px"}}
      [hrow
       [:strong "Release Pipeline"]
       [badge-ui/badge {:skin sk :tone :success} "Passing"]
       [btn-ui/button {:skin sk :variant :tonal :size :sm}
        "Alerts " [badge-ui/badge {:skin sk :tone :danger} "2"]]]]
     [badge-table-demo sk]]))

(defn- actions-parity-view
  [_props]
  [parity-grid
   (fn [sk]
     [vstack 8
      [hrow
       [btn-ui/button {:skin sk :variant :primary :size :sm} "Primary"]
       [btn-ui/button-info {:skin sk} "Info"]
       [btn-ui/help-button {:skin sk :href "https://example.com"
                            :aria-label (str "Help " (name sk))}]]
      [hrow
       [badge-ui/badge {:skin sk :tone :success} "OK"]
       [badge-ui/badge {:skin sk :tone :danger} "Err"]]])])

(defn- buttons-badges-view
  [props]
  [vstack 16 [buttons-variants-view props] [badges-showcase-view props]])

(defn- select-states-grid
  [sk rf-id rf-val]
  (let [req-opts (into [{:option/value nil :option/label "Select..."}]
                       (take 2 skin-opts))
        g-style {:display "grid" :gap "12px" :maxWidth "720px"
                 :gridTemplateColumns "repeat(auto-fit, minmax(220px, 1fr))"}]
    [:div {:style g-style}
     [form-ui/select
      {:select/id "sb-wave2-sel-err" :select/label "Required w/ Error"
       :select/required? true :select/error "Pick a target."
       :select/value nil :select/options req-opts :skin sk}]
     [form-ui/select
      {:select/id "sb-wave2-sel-dis" :select/label "Disabled Select"
       :select/disabled? true :select/value :semantic-css
       :select/options skin-opts :skin sk}]
     [vstack 6
      [form-ui/select {:select/id "sb-wave2-sel-rf" :rf/id rf-id :skin sk
                       :select/label "Re-frame :rf/id" :select/value :unstyled
                       :select/options (take 3 skin-opts)}]
      [:div {:style {:fontSize "12px"}} (str "RF: " (pr-str rf-val))]]]))

(defn- select-form-view
  [{:keys [skin]}]
  (r/with-let [val (r/atom :tailwind-md3)]
    (let [sk (or skin :tailwind-md3)
          rf-id :sb-wave2-rf-select
          rf-val @(rf/subscribe [::rf-sel/value rf-id])]
      [vstack 14
       [:div {:style {:maxWidth "360px"}}
        [form-ui/label {:skin sk :for "sb-wave2-select"} "Form/Label Demo"]
        [form-ui/select
         {:select/id "sb-wave2-select" :select/label "Active Skin Preset"
          :select/helper "Decodes keyword values losslessly."
          :select/value @val :select/options skin-opts
          :on-change #(reset! val %) :skin sk}]
        [:div {:style {:fontSize "12px" :marginTop "6px"}}
         (str "Selected: " (pr-str @val))]]
       [select-states-grid sk rf-id rf-val]])))

(defn- alert-extras
  [sk]
  [vstack 10
   [alert-ui/alert {:skin sk :alert/tone :info
                    :alert/description "Titleless inline status banner."}]
   [alert-ui/alert {:skin sk :alert/tone :warning :alert/title "Unsaved draft"
                    :alert/footer
                    [hrow
                     [btn-ui/button {:skin sk :variant :primary :size :xs}
                      "Save"]
                     [btn-ui/button {:skin sk :size :xs} "Dismiss"]]}
    "Changes are local until committed."]
   [alert-ui/alert {:skin sk :alert/tone :success
                    :alert/description "Compact alert via :slots override."
                    :slots {:root "py-1.5 px-3"}}]])

(defn- alerts-showcase-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [vstack 10
     [lbl "All 4 tones (:info/:success=status, :warning/:danger=alert)"]
     (for [t alert-tones]
       ^{:key (name t)}
       [alert-ui/alert
        {:skin sk :alert/tone t
         :alert/title (str (str/capitalize (name t)) " callout")
         :alert/description (str "role=" (if (#{:danger :warning} t)
                                           "alert" "status") ".")}])
     [lbl "Titleless, footer actions & compact override"]
     [alert-extras sk]]))

(defn- progress-controls
  [sk pct step]
  [vstack 8
   [prog-ui/progress-bar {:skin sk :progress/label "Interactive task"
                          :progress/value @pct :progress/max 100}]
   [hrow
    [btn-ui/button {:skin sk :size :xs :on-click #(step -10)} "-10"]
    [btn-ui/button {:skin sk :size :xs :variant :primary
                    :on-click #(step 10)} "+10"]
    [btn-ui/button {:skin sk :size :xs :variant :tonal
                    :on-click #(reset! pct 0)} "Reset"]]])

(defn- progress-states-view
  [{:keys [skin]}]
  (r/with-let [pct (r/atom 42)]
    (let [sk (or skin :tailwind-md3)
          step #(swap! pct (fn [v] (max 0 (min 100 (+ v %)))))]
      [vstack 10
       [lbl "Static states (0%, 42%, 72%, 100%, hidden pct)"]
       (for [[text val show?] prog-presets]
         ^{:key text}
         [prog-ui/progress-bar {:skin sk :progress/label text
                                :progress/value val :progress/max 100
                                :progress/show-pct? show?}])
       [lbl "Interactive progress controls"]
       [progress-controls sk pct step]])))

(defn- alerts-progress-view
  [props]
  [vstack 16 [alerts-showcase-view props] [progress-states-view props]])

(defn- structured-card
  [sk]
  [card-ui/card {:skin sk}
   [:div {:style {:padding "12px 16px" :fontWeight "600"
                  :borderBottom "1px solid var(--cc-border-subtle)"}}
    [hrow [:span "Deployment Summary"]
     [badge-ui/badge {:skin sk :tone :success} "v2.1"]]]
   [:div {:style {:padding "16px" :fontSize "14px"}}
    "Header, body, and footer composed inside :root."]
   [:div {:style {:padding "10px 16px"
                  :borderTop "1px solid var(--cc-border-subtle)"}}
    [hrow [btn-ui/button {:skin sk :variant :primary :size :xs} "Inspect"]]]])

(defn- cards-showcase-view
  [{:keys [skin]}]
  (r/with-let [picked? (r/atom false)]
    (let [sk (or skin :tailwind-md3)]
      [vstack 12
       [lbl "Static, structured & nested clickable cards"]
       [card-ui/card {:skin sk :style {:padding "16px"}}
        "Plain padded surface card."]
       [structured-card sk]
       [card-ui/card {:skin sk :role "button" :tab-index 0
                      :on-click #(swap! picked? not) :aria-pressed @picked?
                      :style {:padding "14px" :cursor "pointer"}}
        (if @picked? "Selected (click to clear)" "Click card to toggle")
        [card-ui/card {:skin sk :style {:padding "10px" :marginTop "10px"}}
         "Nested surface card."]]])))

(def ^:private static-card-specs
  [["sb-card-open" "Default Expanded" true false "Trigger in <h3>."]
   ["sb-card-closed" "Default Collapsed" false false "Initially hidden."]
   ["sb-card-dis" "Disabled Trigger" false true "Disabled trigger."]])

(defn- static-collapsibles
  [sk]
  (into [vstack 10]
        (for [[cid title open? dis? body] static-card-specs]
          ^{:key cid}
          [card-ui/collapsible-card
           {:skin sk :card/id cid :card/title title
            :card/default-expanded? open? :card/disabled? dis?}
           [:p {:style {:margin 0}} body]])))

(defn- collapsible-modes-view
  [{:keys [skin]}]
  (r/with-let [ext? (r/atom false)]
    (let [sk (or skin :tailwind-md3)
          rf? @(rf/subscribe [::rf-card/expanded? :sb-wave2-rf-card])]
      [vstack 10
       [static-collapsibles sk]
       [hrow
        [btn-ui/button {:skin sk :size :xs :variant :tonal
                        :on-click #(swap! ext? not)}
         (if @ext? "Collapse ext" "Expand ext")]
        [:span {:style {:fontSize "12px"}} (str "Ctrl:" @ext? " RF:" rf?)]]
       [card-ui/collapsible-card
        {:skin sk :card/id "sb-card-ctrl" :card/title "Controlled Mode"
         :card/expanded? @ext? :on-toggle #(reset! ext? %)}
        [:p {:style {:margin 0}} "External atom + :on-toggle."]]
       [card-ui/collapsible-card
        {:skin sk :card/id "sb-card-rf" :rf/id :sb-wave2-rf-card
         :card/title "Re-frame (:rf/id)" :card/default-expanded? true}
        [:p {:style {:margin 0}} "Stored in :cljs-components/state."]]])))

(defn- cards-collapsible-view
  [props]
  [vstack 16 [cards-showcase-view props] [collapsible-modes-view props]])

(defn- make-rich-cols
  [sk on-inspect]
  [(first sample-cols)
   (second sample-cols)
   {:col/key :status :col/label "Status" :col/sortable? true
    :col/render (fn [{:keys [status]}]
                  [badge-ui/badge
                   {:skin sk :tone (get tone-by-status status :default)}
                   status])}
   {:col/key :actions :col/label "Action" :col/sortable? false
    :col/render (fn [row]
                  [btn-ui/button {:skin sk :size :xs
                                  :on-click #(on-inspect row)} "Inspect"])}])

(defn- sort-toolbar
  [sk sort-st picked]
  [hrow
   [:span {:style {:fontSize "12px"}} (str "Sort: " (pr-str @sort-st))]
   [btn-ui/button {:skin sk :size :xs
                   :on-click #(reset! sort-st {:sort/key :name :sort/dir :asc})}
    "Reset Sort"]
   (when @picked
     [badge-ui/badge {:skin sk :tone :info}
      (str "Inspected: " (:name @picked))])])

(defn- sortable-table-view
  [{:keys [skin]}]
  (r/with-let [sort-st (r/atom {:sort/key :name :sort/dir :asc})
               picked (r/atom nil)]
    (let [sk (or skin :tailwind-md3)
          cols (make-rich-cols sk #(reset! picked %))
          col-map (into {} (map (juxt :col/key identity) cols))
          sorted (h-tbl/sort-rows sample-rows @sort-st col-map)]
      [vstack 10
       [sort-toolbar sk sort-st picked]
       [table-ui/data-table
        {:skin sk :table/caption "Extracted Components (Interactive Sort)"
         :table/columns cols :table/rows sorted :table/row-key-fn :id
         :table/sort-state @sort-st
         :on-sort #(swap! sort-st h-tbl/toggle-sort %)}]])))

(defn- table-parity-section
  []
  [parity-grid
   (fn [s]
     [table-ui/data-table
      {:skin s :table/caption (name s)
       :table/columns (take 2 sample-cols)
       :table/rows (take 2 sample-rows)
       :table/row-key-fn :id :sort/key :name :sort/dir :asc}])])

(defn- table-states-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)
        rf-id :sb-wave2-rf-table
        rf-sort @(rf/subscribe [::rf-tbl/sort-state rf-id])]
    [vstack 14
     [lbl "Re-frame (:rf/id) sortable table"]
     [:div {:style {:fontSize "12px"}} (str "RF sort: " (pr-str rf-sort))]
     [table-ui/data-table
      {:skin sk :rf/id rf-id :table/caption "RF Managed Table"
       :table/columns sample-cols :table/rows (take 3 sample-rows)
       :table/row-key-fn :id :sort/key :wave :sort/dir :desc}]
     [lbl "Empty state fallback pattern"]
     [table-ui/data-table
      {:skin sk :table/caption "Empty Table"
       :table/columns sample-cols :table/rows [] :table/row-key-fn :id}]
     [alert-ui/alert {:skin sk :alert/tone :info
                      :alert/description "No rows match current filter."}]
     [lbl "Table skin parity"]
     [table-parity-section]]))

(defn- sql-tokenizer
  [src]
  (let [kws #{"SELECT" "FROM" "WHERE" "ORDER" "BY"}]
    (->> (re-seq #"[A-Za-z_]+|\d+|'[^']*'|\s+|[\s\S]" (or src ""))
         (mapv (fn [tok]
                 {:tok/type (cond
                              (str/blank? tok) :whitespace
                              (contains? kws (str/upper-case tok)) :special
                              (str/starts-with? tok "'") :string
                              (re-matches #"\d+" tok) :number
                              :else :plain)
                  :tok/text tok})))))

(defn- code-samples-section
  [sk]
  [vstack 10
   [code-view/code-pre
    {:skin sk :code/format :edn :aria-label "Sample EDN"
     :code/text "{:library :cljs-components\n :wave 2\n :ready? true}"}]
   [code-view/code-pre
    {:skin sk :code/format :json :aria-label "Sample JSON"
     :code/text "{\n  \"wave\": 2,\n  \"skins\": [\"tailwind-md3\"]\n}"}]
   [code-view/code-pre
    {:skin sk :code/format :sql :code/tokenizer sql-tokenizer
     :aria-label "Sample SQL via custom :code/tokenizer"
     :code/text "SELECT name, wave FROM components WHERE wave = 2"}]])

(defn- display-code-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [vstack 12
     [dd/key-value-list
      {:skin sk :kv/title "Package Facts (Rich Values)"
       :kv/items [["Layer 1" "Pure .cljc state machines"]
                  ["Layer 2" "Isolated Re-frame slices"]
                  ["Layer 3" [badge-ui/badge {:skin sk :tone :info} "3 skins"]]
                  ["Simplicity" "Target >= 80/100"]]}]
     [dd/key-value-list {:skin sk :kv/title "Empty KV List" :kv/items []}]
     [alert-ui/alert {:skin sk :alert/tone :info
                      :alert/description "Fallback when :kv/items is empty."}]
     [code-samples-section sk]]))

(defn- skin-parity-view
  [_props]
  [parity-grid
   (fn [sk]
     [vstack 8
      [badge-ui/badge {:skin sk :tone :info} (str ":" (name sk))]
      [btn-ui/button {:skin sk :variant :primary} "Action"]
      [alert-ui/alert {:skin sk :alert/tone :success
                       :alert/description "Status ok"}]
      [prog-ui/progress-bar {:skin sk :progress/label "Status"
                             :progress/value 60 :progress/max 100}]])])

(def ButtonsAndBadgesStory (bridge/reagent->react buttons-badges-view))
(def ButtonsVariantsSizesStory (bridge/reagent->react buttons-variants-view))
(def ButtonsInteractiveStory (bridge/reagent->react buttons-interactive-view))
(def BadgesShowcaseStory (bridge/reagent->react badges-showcase-view))
(def ActionsSkinParityStory (bridge/reagent->react actions-parity-view))
(def SelectAndFormStory (bridge/reagent->react select-form-view))
(def AlertsAndProgressStory (bridge/reagent->react alerts-progress-view))
(def AlertsShowcaseStory (bridge/reagent->react alerts-showcase-view))
(def ProgressStatesStory (bridge/reagent->react progress-states-view))
(def CardsAndCollapsibleStory (bridge/reagent->react cards-collapsible-view))
(def CardsShowcaseStory (bridge/reagent->react cards-showcase-view))
(def CollapsibleModesStory (bridge/reagent->react collapsible-modes-view))
(def SortableTableStory (bridge/reagent->react sortable-table-view))
(def TableStatesStory (bridge/reagent->react table-states-view))
(def DataDisplayAndCodeStory (bridge/reagent->react display-code-view))
(def Wave2SkinParityStory (bridge/reagent->react skin-parity-view))
