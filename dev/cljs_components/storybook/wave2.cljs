(ns cljs-components.storybook.wave2
  "Wave 2 Storybook showcase exports for core action, form, and display UI."
  (:require [cljs-components.storybook.bridge :as bridge]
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
            [cljs-components.ui.table :as table-ui]))

(def ^:private sample-cols
  [{:col/key :name :col/label "Component" :col/sortable? true}
   {:col/key :wave :col/label "Wave" :col/sortable? true}
   {:col/key :status :col/label "Status" :col/sortable? false}])

(def ^:private sample-rows
  [{:id 1 :name "text-field" :wave 1 :status "Ready"}
   {:id 2 :name "code-input" :wave 1 :status "Ready"}
   {:id 3 :name "data-table" :wave 2 :status "Ready"}
   {:id 4 :name "button" :wave 2 :status "Ready"}])

(defn- buttons-badges-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [:div {:style {:display "flex" :flexDirection "column" :gap "16px"}}
     [:div {:style {:display "flex" :flexWrap "wrap" :gap "8px"
                    :alignItems "center"}}
      [btn-ui/button {:skin sk} "Default"]
      [btn-ui/button {:skin sk :variant :primary} "Primary"]
      [btn-ui/button {:skin sk :variant :tonal} "Tonal"]
      [btn-ui/button {:skin sk :variant :danger} "Danger"]
      [btn-ui/button-info {:skin sk} "Info XS"]
      [btn-ui/button {:skin sk :disabled true} "Disabled"]
      [btn-ui/help-button {:skin sk :href "https://example.com"}]]
     [:div {:style {:display "flex" :flexWrap "wrap" :gap "8px"}}
      [badge-ui/badge {:skin sk} "Neutral"]
      [badge-ui/badge {:skin sk :tone :info} "Info"]
      [badge-ui/badge {:skin sk :tone :success} "Success"]
      [badge-ui/badge {:skin sk :tone :warning} "Warning"]
      [badge-ui/badge {:skin sk :tone :danger} "Danger"]]]))

(defn- select-form-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [:div {:style {:maxWidth "320px"}}
     [form-ui/select
      {:select/id "sb-wave2-select"
       :select/label "Active Skin Preset"
       :select/helper "Decodes keyword values losslessly."
       :select/value :tailwind-md3
       :select/options [{:option/value :tailwind-md3
                         :option/label "Tailwind MD3"}
                        {:option/value :semantic-css
                         :option/label "Semantic CSS"}
                        {:option/value :unstyled
                         :option/label "Unstyled"}]
       :skin sk}]]))

(defn- alerts-progress-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [:div {:style {:display "flex" :flexDirection "column" :gap "12px"}}
     [alert-ui/alert {:skin sk :alert/tone :info :alert/title "Heads up"
                      :alert/description "Status uses role=status."}]
     [alert-ui/alert {:skin sk :alert/tone :danger
                      :alert/title "Validation failed"
                      :alert/description "Danger uses role=alert."}]
     [prog-ui/progress-bar {:skin sk :progress/label "Wave 2 Progress"
                            :progress/value 72 :progress/max 100}]]))

(defn- cards-collapsible-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [:div {:style {:display "flex" :flexDirection "column" :gap "12px"}}
     [card-ui/card {:skin sk :style {:padding "16px"}}
      "Static elevated surface card."]
     [card-ui/collapsible-card {:skin sk :card/id "sb-card-1"
                                :card/title "Collapsible Details"
                                :card/default-expanded? true}
      [:p {:style {:margin 0}}
       "Trigger sits inside an <h3> with aria-expanded."]]]))

(defn- sortable-table-view
  [{:keys [skin]}]
  [table-ui/data-table
   {:table/caption "Extracted Components"
    :table/columns sample-cols
    :table/rows sample-rows
    :table/row-key-fn :id
    :sort/key :name
    :sort/dir :asc
    :skin (or skin :tailwind-md3)}])

(defn- display-code-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [:div {:style {:display "flex" :flexDirection "column" :gap "12px"}}
     [dd/key-value-list
      {:skin sk :kv/title "Package Facts"
       :kv/items [["Layer 1" "Pure .cljc"]
                  ["Layer 2" "Isolated Re-frame"]
                  ["Layer 3" "Open defmulti skins"]]}]
     [code-view/code-pre
      {:skin sk :code/format :edn :aria-label "Sample EDN"
       :code/text "{:library :cljs-components\n :wave 2\n :accessible? true}"}]]))

(defn- skin-parity-view
  [_props]
  [:div {:style {:display "grid"
                 :gridTemplateColumns "repeat(auto-fit, minmax(220px, 1fr))"
                 :gap "16px"}}
   (for [skin [:tailwind-md3 :semantic-css :unstyled]]
     ^{:key (name skin)}
     [:div {:style {:display "flex" :flexDirection "column" :gap "8px"}}
      [badge-ui/badge {:skin skin :tone :info} (str ":" (name skin))]
      [btn-ui/button {:skin skin :variant :primary} "Action"]
      [prog-ui/progress-bar {:skin skin :progress/label "Status"
                             :progress/value 60 :progress/max 100}]])])

(def ButtonsAndBadgesStory (bridge/reagent->react buttons-badges-view))
(def SelectAndFormStory (bridge/reagent->react select-form-view))
(def AlertsAndProgressStory (bridge/reagent->react alerts-progress-view))
(def CardsAndCollapsibleStory (bridge/reagent->react cards-collapsible-view))
(def SortableTableStory (bridge/reagent->react sortable-table-view))
(def DataDisplayAndCodeStory (bridge/reagent->react display-code-view))
(def Wave2SkinParityStory (bridge/reagent->react skin-parity-view))
