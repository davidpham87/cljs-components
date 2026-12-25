(ns cljs-components.storybook.icons
  "Storybook showcases for tree-shakeable SVG icons and tree nav drawer."
  (:require [cljs-components.storybook.bridge :as bridge]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.button :as btn-ui]
            [cljs-components.ui.icons :as icons]
            [cljs-components.ui.navigation :as nav-ui]
            [reagent.core :as r]))

(def ^:private icon-catalog
  [["menu" icons/menu] ["x" icons/x]
   ["chevron-right" icons/chevron-right] ["chevron-down" icons/chevron-down]
   ["chevron-left" icons/chevron-left] ["chevron-up" icons/chevron-up]
   ["check" icons/check] ["minus" icons/minus] ["plus" icons/plus]
   ["search" icons/search] ["copy" icons/copy] ["sun" icons/sun]
   ["moon" icons/moon] ["monitor" icons/monitor] ["info" icons/info]
   ["alert-circle" icons/alert-circle] ["alert-triangle" icons/alert-triangle]
   ["check-circle" icons/check-circle] ["upload" icons/upload]
   ["file" icons/file] ["folder" icons/folder]
   ["folder-open" icons/folder-open] ["calendar" icons/calendar]
   ["external-link" icons/external-link] ["trash" icons/trash]
   ["edit" icons/edit] ["settings" icons/settings]
   ["eye" icons/eye] ["eye-off" icons/eye-off] ["home" icons/home]
   ["arrow-up" icons/arrow-up] ["arrow-down" icons/arrow-down]
   ["refresh" icons/refresh]])

(defn- icon-tile
  [skin [lbl icon-fn]]
  [:div {:key lbl
         :style {:display "flex" :flex-direction "column"
                 :align-items "center" :gap "8px" :padding "12px"
                 :border "1px solid var(--cc-border-subtle)"
                 :border-radius "10px" :background "var(--cc-surface)"}}
   [icon-fn {:skin skin :size 20}]
   [:span {:style {:font-size "11px" :font-family "monospace"
                   :color "var(--cc-text-secondary)"}} lbl]])

(defn- icon-sizes-row
  [s]
  [:div {:style {:display "flex" :align-items "center" :gap "16px"
                 :flex-wrap "wrap"}}
   [:strong {:style {:font-size "13px"}} "Sizes & labels:"]
   [icons/search {:skin s :size 14}]
   [icons/search {:skin s :size 20}]
   [icons/search {:skin s :size 28 :stroke-width 1.5 :aria-label "Search"}]
   [icons/check-circle {:skin s :size 24 :style {:color "var(--cc-success)"}}]
   [icons/alert-triangle {:skin s :size 24 :style {:color "var(--cc-warning)"}}]
   [icons/alert-circle {:skin s :size 24 :style {:color "var(--cc-danger)"}}]])

(defn- icons-catalog-view
  [{:keys [skin]}]
  (let [s (or skin :tailwind-md3)]
    [:div {:style {:display "flex" :flex-direction "column" :gap "20px"}}
     (icon-sizes-row s)
     [:div {:style {:display "grid"
                    :grid-template-columns
                    "repeat(auto-fill, minmax(120px, 1fr))"
                    :gap "10px"}}
      (for [entry icon-catalog]
        ^{:key (first entry)} [icon-tile s entry])]]))

(def ^:private tree-drawer-items
  [{:nav/id :home :nav/label "Overview" :nav/icon [icons/home {:size 16}]}
   {:nav/id :docs :nav/label "Documentation"
    :nav/icon [icons/folder {:size 16}]
    :nav/children
    [{:nav/id :guides :nav/label "Guides" :nav/icon [icons/folder {:size 16}]
      :nav/children
      [{:nav/id :quickstart :nav/label "Quickstart"
        :nav/icon [icons/file {:size 16}]}
       {:nav/id :theming :nav/label "Theming"
        :nav/icon [icons/sun {:size 16}] :nav/badge "New"}]}
     {:nav/id :api :nav/label "API Reference"
      :nav/icon [icons/file {:size 16}]}]}
   {:nav/id :settings :nav/label "Settings"
    :nav/icon [icons/settings {:size 16}]
    :nav/children
    [{:nav/id :appearance :nav/label "Appearance"
      :nav/icon [icons/eye {:size 16}]}
     {:nav/id :uploads :nav/label "Uploads"
      :nav/icon [icons/upload {:size 16}]}]}])

(defn- tree-drawer-controls
  [s open? active]
  [:div {:style {:display "flex" :align-items "center" :gap "12px"}}
   [btn-ui/button {:skin s :variant :primary :on-click #(reset! open? true)}
    "Open standalone tree drawer"]
   [:span {:style {:font-size "13px" :color "var(--cc-text-secondary)"}}
    (str "Selected: " (name @active))]])

(defn- tree-drawer-view
  [{:keys [skin]}]
  (r/with-let [open? (r/atom false)
               active (r/atom :quickstart)]
    (let [s (or skin :tailwind-md3)
          st {:nav/id "sb-tree-nav" :nav/drawer-open? @open?}]
      [:div {:style {:display "flex" :flex-direction "column" :gap "14px"}}
       [nav-ui/top-bar
        {:rf/id :sb-tree-topbar :nav/id "sb-tree-tb"
         :nav/brand "Docs Studio" :nav/items tree-drawer-items
         :nav/default-expanded #{:docs} :nav/active-id @active
         :skin s :on-select #(reset! active %)}]
       (tree-drawer-controls s open? active)
       [nav-ui/nav-drawer
        {:state st :items tree-drawer-items :active-id @active
         :brand "Navigation" :skin s :nav/default-expanded #{:docs :guides}
         :on-select #(reset! active %) :on-close #(reset! open? false)}]])))

(def IconsCatalogStory
  "React export showcasing all 33 tree-shakeable SVG icons."
  (bridge/reagent->react icons-catalog-view))

(def TreeDrawerStory
  "React export showcasing recursive :nav/children tree navigation drawer."
  (bridge/reagent->react tree-drawer-view))
