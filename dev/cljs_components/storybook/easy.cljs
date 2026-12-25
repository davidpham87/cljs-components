(ns cljs-components.storybook.easy
  "Storybook showcase demonstrating one :choices vector driving multiple
  components with unified key-based state retrieval via rf.state."
  (:require [cljs-components.easy :as easy]
            [cljs-components.rf.state :as rf-state]
            [cljs-components.storybook.bridge :as bridge]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.icons :as icons]
            [re-frame.core :as rf]))

(def ^:private shared-choices
  [{:id :home :label "Overview" :icon [icons/home {:size 16}]
    :content "Welcome to the unified :choices API."}
   {:id :docs :label "Documentation" :icon [icons/folder {:size 16}]
    :children
    [{:id :guide :label "Quickstart" :icon [icons/file {:size 16}]
      :content "Define {:id :label :icon :children} once."}
     {:id :api :label "API Reference" :icon [icons/settings {:size 16}]
      :content "Read any component via ::rf-state/value."}]}
   {:id :settings :label "Settings" :icon [icons/settings {:size 16}]
    :content "Controls share the same :id state lookup."}])

(def ^:private tracked-keys
  [:sb-easy-nav :sb-easy-sel :sb-easy-rad :sb-easy-tags
   :sb-easy-view :sb-easy-live :sb-easy-name])

(defn- state-readout
  []
  (let [snapshot @(rf/subscribe [::rf-state/values tracked-keys])]
    [:pre {:style {:margin "0" :padding "12px" :border-radius "10px"
                   :border "1px solid var(--cc-border-subtle)"
                   :background "var(--cc-surface)" :font-size "12px"
                   :overflow-x "auto"}}
     (pr-str snapshot)]))

(defn- easy-controls-grid
  [s]
  [:div {:style {:display "grid" :gap "14px"
                 :grid-template-columns
                 "repeat(auto-fit, minmax(220px, 1fr))"}}
   [easy/select {:id :sb-easy-sel :label "Section (select)"
                 :choices shared-choices :skin s}]
   [easy/toggle-group {:id :sb-easy-view :label "View (toggle-group)"
                       :choices [:list :grid :tree] :skin s}]
   [easy/text-field {:id :sb-easy-name :label "Workspace name"
                     :placeholder "cljs-studio" :skin s}]
   [easy/switch {:id :sb-easy-live :label "Live preview" :skin s}]
   [easy/radio-group {:id :sb-easy-rad :label "Target (radio-group)"
                      :choices shared-choices :skin s}]
   [easy/checkbox-group {:id :sb-easy-tags :label "Flags (checkbox-group)"
                         :choices [:a11y :pbt :tree-shake] :skin s}]])

(defn- easy-api-view
  [{:keys [skin]}]
  (let [s (or skin :tailwind-md3)]
    [:div {:style {:display "flex" :flex-direction "column" :gap "16px"}}
     [easy/top-bar {:id :sb-easy-nav :brand "Unified API"
                    :choices shared-choices
                    :default-expanded #{:docs} :skin s}]
     [easy/nav-tabs {:id :sb-easy-tabs :label "Quick links"
                     :choices shared-choices :skin s}]
     (easy-controls-grid s)
     [easy/tree-view {:id :sb-easy-tree :label "Navigation tree"
                      :choices shared-choices
                      :default-expanded #{:docs} :skin s}]
     [:div [:strong {:style {:font-size "13px"}}
            "Live @(rf/subscribe [::rf-state/values ...])"]
      [state-readout]]]))

(def EasyApiStory
  "React export showcasing the unified easy API and rf.state batch lookup."
  (bridge/reagent->react easy-api-view))
