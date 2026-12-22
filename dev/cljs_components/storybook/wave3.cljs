(ns cljs-components.storybook.wave3
  "Wave 3 Storybook showcase exports for layout, split-view, tabs, nav, dialog."
  (:require [cljs-components.rf.dialog :as rf-dlg]
            [cljs-components.storybook.bridge :as bridge]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.button :as btn-ui]
            [cljs-components.ui.dialog :as dlg-ui]
            [cljs-components.ui.layout :as layout]
            [cljs-components.ui.navigation :as nav-ui]
            [cljs-components.ui.sidebar :as sb-ui]
            [cljs-components.ui.split-view :as sv-ui]
            [cljs-components.ui.tabs :as tabs-ui]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(def ^:private sample-nav
  [{:nav/id :overview :nav/label "Overview" :nav/badge "New"}
   {:nav/id :tokens :nav/label "Tokens"}
   {:nav/id :dialogs :nav/label "Dialogs" :nav/badge "3"}])

(def ^:private sample-tabs
  [{:tab/id :api :tab/label "API" :tab/content "Pure .cljc contract map."}
   {:tab/id :disabled :tab/label "Disabled" :tab/disabled? true
    :tab/content "Skipped by Arrow keys."}
   {:tab/id :a11y :tab/label "A11y"
    :tab/content "Roving tabindex, no aria-controls."}])

(defn- layout-headers-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [layout/container {:skin sk}
     [layout/page-header
      {:skin sk
       :title "Workspace"
       :subtitle "Composable layout primitives without domain leakage."
       :actions [btn-ui/button {:skin sk :variant :primary :size :sm} "New"]}]
     [layout/section {:skin sk}
      [layout/section-header
       {:skin sk :title "Tool View"
        :description "Framed surface for focused tasks."}]
      [layout/tool-view
       {:skin sk :title "Inspector"
        :actions [btn-ui/button {:skin sk :size :xs} "Reset"]}
       "Body content lives cleanly inside the tool surface."]]]))

(defn- split-view-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [:div {:style {:height "240px"}}
     [sv-ui/split-view
      {:split/id "sb-split"
       :split/ratio :1-2
       :split/left-label "Editor"
       :split/right-label "Preview"
       :skin sk}
      "Left pane content (isolated state)."
      "Right pane content (resize or toggle mode)."]]))

(defn- tabs-nav-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    (r/with-let [nav-id (r/atom :overview)]
      [:div {:style {:display "flex" :flexDirection "column" :gap "20px"}}
       [tabs-ui/tabs
        {:tabs/id "sb-tabs"
         :tabs/aria-label "Component specs"
         :tabs/items sample-tabs
         :skin sk}]
       [tabs-ui/nav-tabs
        {:nav/aria-label "Section navigation"
         :nav/items sample-nav
         :nav/active-id @nav-id
         :on-select #(reset! nav-id %)
         :skin sk}]])))

(defn- sidebar-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    (r/with-let [active (r/atom :overview)]
      [:div {:style {:maxWidth "260px"}}
       [sb-ui/sidebar
        {:nav/aria-label "Documentation"
         :nav/items sample-nav
         :nav/active-id @active
         :on-select #(reset! active %)
         :skin sk}]])))

(defn- top-bar-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [nav-ui/top-bar
     {:nav/id "sb-topbar"
      :nav/brand "cljs-components"
      :nav/items sample-nav
      :nav/active-id :overview
      :nav/actions [btn-ui/button {:skin sk :size :xs :variant :tonal} "Help"]
      :skin sk}]))

(defn- modal-footer
  [sk]
  [:form {:method "dialog" :style {:display "flex" :gap "8px"}}
   [btn-ui/button {:skin sk :type "submit" :value "cancel"} "Cancel"]
   [btn-ui/button {:skin sk :variant :primary
                   :type "submit" :value "confirm"} "Confirm"]])

(defn- modal-dialog-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [:div
     [btn-ui/button
      {:skin sk :variant :primary
       :on-click #(rf/dispatch [::rf-dlg/open :sb-modal {}])}
      "Open Modal Dialog"]
     [dlg-ui/modal-dialog
      {:rf/id :sb-modal
       :dialog/id "sb-modal-el"
       :dialog/title "Native Modal Dialog"
       :dialog/description "Uses showModal(), Esc close, and returnValue."
       :dialog/closedby :any
       :dialog/footer (modal-footer sk)
       :skin sk}
      "Press Escape or click outside to dismiss."]]))

(defn- skin-parity-view
  [_props]
  [:div {:style {:display "grid"
                 :gridTemplateColumns "repeat(auto-fit, minmax(240px, 1fr))"
                 :gap "16px"}}
   (for [skin [:tailwind-md3 :semantic-css :unstyled]]
     ^{:key (name skin)}
     [:div {:style {:display "flex" :flexDirection "column" :gap "10px"}}
      [layout/section-header {:skin skin :title (str ":" (name skin))}]
      [tabs-ui/tabs
       {:tabs/id (str "sb-p-" (name skin))
        :tabs/aria-label (str (name skin) " tabs")
        :tabs/items sample-tabs
        :skin skin}]])])

(def LayoutAndHeadersStory (bridge/reagent->react layout-headers-view))
(def SplitViewStory (bridge/reagent->react split-view-view))
(def TabsAndNavTabsStory (bridge/reagent->react tabs-nav-view))
(def SidebarStory (bridge/reagent->react sidebar-view))
(def TopBarAndDrawerStory (bridge/reagent->react top-bar-view))
(def ModalDialogStory (bridge/reagent->react modal-dialog-view))
(def Wave3SkinParityStory (bridge/reagent->react skin-parity-view))
