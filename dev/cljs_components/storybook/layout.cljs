(ns cljs-components.storybook.layout
  "layout Storybook showcase exports for layout, split-view, tabs, nav, dialog."
  (:require [cljs-components.rf.dialog :as rf-dlg]
            [cljs-components.rf.navigation :as rf-nav]
            [cljs-components.rf.split-view :as rf-sv]
            [cljs-components.rf.tabs :as rf-tabs]
            [cljs-components.storybook.bridge :as bridge]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.badge :as badge-ui]
            [cljs-components.ui.button :as btn-ui]
            [cljs-components.ui.dialog :as dlg-ui]
            [cljs-components.ui.layout :as layout]
            [cljs-components.ui.navigation :as nav-ui]
            [cljs-components.ui.sidebar :as sb-ui]
            [cljs-components.ui.split-view :as sv-ui]
            [cljs-components.ui.tabs :as tabs-ui]
            [cljs-components.ui.text-input :as ti-ui]
            [clojure.string :as str]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(def ^:private all-skins [:tailwind-md3 :semantic-css :unstyled])
(def ^:private split-ratios [:1-1 :1-2 :2-1 :1-3])
(def ^:private closedby-modes [:any :closerequest :none])

(def ^:private sample-nav
  [{:nav/id :overview :nav/label "Overview" :nav/badge "New"}
   {:nav/id :tokens :nav/label "Tokens"}
   {:nav/id :dialogs :nav/label "Dialogs" :nav/badge "3"}])

(def ^:private nav-with-states
  [{:nav/id :overview :nav/label "Overview" :nav/badge "New"}
   {:nav/id :tokens :nav/label "Tokens" :nav/href "#tokens"}
   {:nav/id :dialogs :nav/label "Dialogs" :nav/badge "3"}
   {:nav/id :legacy :nav/label "Legacy (disabled)" :nav/disabled? true}])

(def ^:private rich-tabs
  [{:tab/id :api :tab/label "API"
    :tab/content
    [:div
     [:strong "Open-map contract"]
     [:p {:style {:margin "4px 0 0"}}
      "Pass :tabs/items, :tabs/orientation, and optional :tabs/active-id."]]}
   {:tab/id :disabled :tab/label "Disabled" :tab/disabled? true
    :tab/content "Skipped by Arrow keys."}
   {:tab/id :a11y :tab/label "A11y"
    :tab/content
    [:div
     [:strong "WAI-ARIA APG keyboard model"]
     [:p {:style {:margin "4px 0 0"}}
      "Roving tabindex, ArrowLeft/Right/Home/End, no aria-controls."]]}])

(def ^:private box-style
  {:padding "10px 12px"
   :border "1px dashed var(--cc-border-subtle)"
   :borderRadius "8px"
   :background "var(--cc-surface)"
   :fontSize "12px"})

(def ^:private hint-style
  {:margin "0" :fontSize "12px" :color "var(--cc-text-secondary)"})

(def ^:private col-style
  {:display "flex" :flexDirection "column" :gap "14px"})

(def ^:private row-wrap-style
  {:display "flex" :flexWrap "wrap" :alignItems "center" :gap "8px"})

(defn- demo-box
  [label]
  [:div {:style box-style} label])

(defn- skin-or-default
  [props]
  (or (:skin props) :tailwind-md3))

(defn- readout-badge
  [sk label val]
  [badge-ui/badge {:skin sk :tone :info} (str label ": " val)])

(defn- layout-headers-view
  [props]
  (let [sk (skin-or-default props)]
    [layout/container {:skin sk}
     [layout/page-header
      {:skin sk :title "Workspace"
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

(defn- grid-style
  [min-px]
  {:display "grid"
   :gridTemplateColumns (str "repeat(auto-fit, minmax(" min-px "px, 1fr))")
   :gap "12px"})

(defn- layout-grid-demo
  [sk]
  [layout/section {:skin sk}
   [layout/section-header {:skin sk :title "layout/grid & flex"}]
   [layout/grid {:skin sk :style (grid-style 140)}
    (demo-box "Grid 1") (demo-box "Grid 2") (demo-box "Grid 3")]
   [layout/flex-row {:skin sk :style {:flexWrap "wrap" :marginTop "10px"}}
    (demo-box "Row A") (demo-box "Row B") (demo-box "Row C")]
   [layout/flex-col {:skin sk :style {:marginTop "10px" :maxWidth "240px"}}
    (demo-box "Col 1") (demo-box "Col 2")]])

(defn- layout-primitives-view
  [props]
  (let [sk (skin-or-default props)]
    [layout/page-container {:skin sk :style {:minHeight "auto" :padding "12px"}}
     [layout/header {:skin sk}
      [layout/section-header
       {:skin sk :title "page-container + header + main"
        :description "Use :class, :slots, or :style for cols, gap, wrap."}]]
     [layout/main {:skin sk}
      [layout/container {:skin sk}
       (layout-grid-demo sk)]]]))

(defn- mini-page-actions
  [sk]
  [layout/flex-row {:skin sk}
   [badge-ui/badge {:skin sk :tone :success} "Ready"]
   [btn-ui/button {:skin sk :variant :primary :size :xs} "Deploy"]])

(defn- composed-mini-page-view
  [props]
  (let [sk (skin-or-default props)]
    [layout/page-container {:skin sk :style {:minHeight "auto" :padding "12px"}}
     [layout/container {:skin sk}
      [layout/page-header
       {:skin sk :title "Design System"
        :subtitle "Mini page composing all layout containers."
        :actions (mini-page-actions sk)}]
      [layout/main {:skin sk}
       [layout/section {:skin sk}
        [layout/grid {:skin sk :style (grid-style 220)}
         [layout/tool-view {:skin sk :title "Tokens"} "Surface & text vars."]
         [layout/tool-view {:skin sk :title "Skins"}
          [layout/flex-col {:skin sk}
           (demo-box ":tailwind-md3") (demo-box ":semantic-css")]]]]]]]))

(defn- layout-skin-parity-view
  [_props]
  [:div {:style (grid-style 220)}
   (for [sk all-skins]
     ^{:key (name sk)}
     [:div {:style col-style}
      [layout/section-header {:skin sk :title (str ":" (name sk))}]
      [layout/tool-view
       {:skin sk :title "Tool View"
        :actions [btn-ui/button {:skin sk :size :xs} "Run"]}
       [layout/flex-row {:skin sk}
        (demo-box "A") (demo-box "B")]]])])

(defn- ratio-switcher
  [sk ratio-atom]
  [:div {:style row-wrap-style}
   (readout-badge sk "Ratio" (name @ratio-atom))
   (for [rt split-ratios]
     ^{:key (name rt)}
     [btn-ui/button
      {:skin sk :size :xs
       :variant (when (= rt @ratio-atom) :primary)
       :on-click #(reset! ratio-atom rt)}
      (name rt)])])

(defn- split-view-view
  [props]
  (let [sk (skin-or-default props)]
    (r/with-let [ratio (r/atom :1-2)]
      [:div {:style col-style}
       (ratio-switcher sk ratio)
       [:p {:style hint-style}
        "Mobile keys: ArrowLeft/Right/Home/End. "
        "Note: :semantic-css applies ratio & mode pane widths."]
       [:div {:style {:height "210px"}}
        ^{:key (name @ratio)}
        [sv-ui/split-view
         {:split/id "sb-split" :split/ratio @ratio
          :split/left-label "Editor" :split/right-label "Preview" :skin sk}
         [:div "Left pane (isolated state)."]
         [:div "Right pane (toggle Split / Editor / Preview)."]]]])))

(defn- split-rf-controls
  [sk rf-id]
  (let [st @(rf/subscribe [::rf-sv/state rf-id])]
    [:div {:style row-wrap-style}
     (readout-badge sk "RF mode" (name (or (:split/desktop-mode st) :split)))
     (for [m [:split :left :right]]
       ^{:key (name m)}
       [btn-ui/button
        {:skin sk :size :xs
         :variant (when (= m (:split/desktop-mode st)) :primary)
         :on-click #(rf/dispatch [::rf-sv/set-desktop-mode rf-id m {}])}
        (str ":" (name m))])]))

(defn- split-view-modes-view
  [props]
  (let [sk (skin-or-default props)]
    [:div {:style col-style}
     [layout/section-header
      {:skin sk :title "Re-frame :rf/id mode"
       :description "External dispatch updates desktop mode via ::rf-sv."}]
     (split-rf-controls sk :sb-split-rf)
     [:div {:style {:height "180px"}}
      [sv-ui/split-view
       {:rf/id :sb-split-rf :split/id "sb-split-rf" :split/ratio :2-1
        :split/left-label "Query" :split/right-label "Results" :skin sk}
       "Query pane driven by Re-frame."
       "Results pane hides when mode is :left."]]]))

(defn- nav-tabs-panel
  [sk active-atom]
  [:div {:style col-style}
   [layout/section-header
    {:skin sk :title "Semantic nav-tabs"
     :description "Uses <nav> + aria-current=page (no :nav/badge in src)."}]
   [tabs-ui/nav-tabs
    {:nav/aria-label "Section navigation"
     :nav/items nav-with-states
     :nav/active-id @active-atom
     :on-select #(reset! active-atom %)
     :skin sk}]
   (readout-badge sk "Active nav" (name @active-atom))])

(defn- tabs-nav-view
  [props]
  (let [sk (skin-or-default props)]
    (r/with-let [nav-id (r/atom :overview)]
      [:div {:style col-style}
       [:p {:style hint-style}
        "Keyboard: ArrowLeft/Right/Home/End skips disabled tab."]
       [tabs-ui/tabs
        {:tabs/id "sb-tabs" :tabs/aria-label "Component specs"
         :tabs/items rich-tabs :skin sk}]
       (nav-tabs-panel sk nav-id)])))

(defn- tabs-ctrl-demo
  [sk active-atom]
  [:div {:style col-style}
   [:div {:style row-wrap-style}
    (readout-badge sk "Controlled" (name @active-atom))
    (for [tid [:api :a11y]]
      ^{:key (name tid)}
      [btn-ui/button {:skin sk :size :xs :on-click #(reset! active-atom tid)}
       (str "Set :" (name tid))])]
   [tabs-ui/tabs
    {:tabs/id "sb-tabs-ctrl" :tabs/items rich-tabs
     :tabs/active-id @active-atom :on-change #(reset! active-atom %)
     :skin sk}]])

(defn- tabs-rf-vertical-demo
  [sk]
  (let [rf-st @(rf/subscribe [::rf-tabs/state :sb-tabs-rf])]
    [:div {:style col-style}
     [:div {:style row-wrap-style}
      (readout-badge sk "RF active" (name (or (:tabs/active-id rf-st) :api)))
      [btn-ui/button
       {:skin sk :size :xs
        :on-click #(rf/dispatch [::rf-tabs/select :sb-tabs-rf :a11y
                                 rich-tabs {}])}
       "Dispatch :a11y"]]
     [tabs-ui/tabs
      {:rf/id :sb-tabs-rf :tabs/id "sb-tabs-rf"
       :tabs/orientation :vertical :tabs/activation :manual
       :tabs/aria-label "Vertical manual tabs" :tabs/items rich-tabs
       :skin sk}]]))

(defn- tabs-variants-view
  [props]
  (let [sk (skin-or-default props)]
    (r/with-let [ctrl (r/atom :api)]
      [:div {:style col-style}
       (tabs-ctrl-demo sk ctrl)
       [:p {:style hint-style}
        "Vertical + :manual activation: ArrowUp/Down moves, Enter activates."]
       (tabs-rf-vertical-demo sk)])))

(defn- sidebar-view
  [props]
  (let [sk (skin-or-default props)]
    (r/with-let [active (r/atom :overview)]
      [:div {:style col-style}
       (readout-badge sk "Active" (name @active))
       [:div {:style {:maxWidth "260px"}}
        [sb-ui/sidebar
         {:nav/aria-label "Documentation" :nav/items nav-with-states
          :nav/active-id @active :on-select #(reset! active %) :skin sk}]]])))

(defn- sidebar-rf-pane
  [sk]
  (let [st @(rf/subscribe [::rf-nav/state :sb-sb-rf])
        cur (or (:nav/active-id st) :overview)]
    [layout/grid
     {:skin sk :style {:gridTemplateColumns "220px 1fr"}}
     [sb-ui/sidebar
      {:rf/id :sb-sb-rf :nav/id "sb-sb-rf" :nav/ordered? true
       :nav/aria-label "Ordered guide" :nav/items sample-nav :skin sk}]
     [layout/tool-view
      {:skin sk :title (str "Section: " (name cur))
       :actions [btn-ui/button
                 {:skin sk :size :xs
                  :on-click #(rf/dispatch [::rf-nav/select :sb-sb-rf :dialogs
                                           {}])}
                 "Jump :dialogs"]}
      "Content updates from Re-frame ::rf-nav/state."]]))

(defn- sidebar-workspace-view
  [props]
  (let [sk (skin-or-default props)]
    [:div {:style col-style}
     (sidebar-rf-pane sk)
     [:div {:style (grid-style 200)}
      (for [s all-skins]
        ^{:key (name s)}
        [:div {:style col-style}
         [layout/section-header {:skin s :title (str ":" (name s))}]
         [sb-ui/sidebar
          {:nav/aria-label (str (name s) " sidebar")
           :nav/items sample-nav :nav/active-id :overview :skin s}]])]]))

(defn- standalone-drawer
  [sk open? active]
  [nav-ui/nav-drawer
   {:state {:nav/id "sb-drawer-only" :nav/active-id @active
            :nav/drawer-open? @open?}
    :items sample-nav :active-id @active :brand "cljs-components"
    :nav/menu-label "Standalone navigation drawer"
    :footer [:p {:style hint-style} "Press Esc or click backdrop to close."]
    :on-select #(reset! active %) :on-close #(reset! open? false) :skin sk}])

(defn- top-bar-view
  [props]
  (let [sk (skin-or-default props)]
    (r/with-let [active (r/atom :overview) drawer-open? (r/atom false)]
      [:div {:style col-style}
       [nav-ui/top-bar
        {:nav/id "sb-topbar" :nav/brand "cljs-components"
         :nav/items sample-nav :nav/active-id @active
         :nav/drawer-footer [:span {:style hint-style} "v0.1 · wave 3"]
         :nav/actions [btn-ui/button {:skin sk :size :xs :variant :tonal}
                       "Help"]
         :on-select #(reset! active %) :skin sk}]
       [:div {:style row-wrap-style}
        (readout-badge sk "Active" (name @active))
        [btn-ui/button {:skin sk :variant :primary :size :sm
                        :on-click #(reset! drawer-open? true)}
         "Open Standalone Drawer"]]
       (standalone-drawer sk drawer-open? active)])))

(defn- top-bar-modes-view
  [props]
  (let [sk (skin-or-default props)
        st @(rf/subscribe [::rf-nav/state :sb-tb-rf])]
    [:div {:style col-style}
     [:div {:style row-wrap-style}
      (readout-badge sk "RF drawer" (str (boolean (:nav/drawer-open? st))))
      [btn-ui/button
       {:skin sk :size :xs
        :on-click #(rf/dispatch [::rf-nav/set-drawer-open :sb-tb-rf true {}])}
       "Dispatch Open Drawer"]]
     [nav-ui/top-bar
      {:rf/id :sb-tb-rf :nav/id "sb-tb-rf" :nav/brand "RF App"
       :nav/items sample-nav :skin sk}]
     (for [s all-skins]
       ^{:key (name s)}
       [:div [:p {:style hint-style} (str ":" (name s))]
        [nav-ui/top-bar {:nav/id (str "sb-tb-" (name s)) :nav/brand "Brand"
                         :nav/items sample-nav :nav/active-id :tokens
                         :skin s}]])]))

(defn- modal-footer
  [sk]
  [:form {:method "dialog" :style {:display "flex" :gap "8px"}}
   [btn-ui/button {:skin sk :type "submit" :value "cancel"} "Cancel"]
   [btn-ui/button {:skin sk :variant :primary
                   :type "submit" :value "confirm"} "Confirm"]])

(defn- modal-dialog-view
  [props]
  (let [sk (skin-or-default props)
        st @(rf/subscribe [::rf-dlg/state :sb-modal])]
    [:div {:style col-style}
     [:div {:style row-wrap-style}
      [btn-ui/button
       {:skin sk :variant :primary
        :on-click #(rf/dispatch [::rf-dlg/open :sb-modal {}])}
       "Open Modal Dialog"]
      (readout-badge sk "returnValue"
                     (pr-str (or (:dialog/return-value st) "")))]
     [dlg-ui/modal-dialog
      {:rf/id :sb-modal :dialog/id "sb-modal-el"
       :dialog/title "Native Modal Dialog"
       :dialog/description "Uses showModal(), Esc close, and returnValue."
       :dialog/closedby :any :dialog/footer (modal-footer sk) :skin sk}
      "Press Escape or click outside to dismiss."]]))

(defn- closedby-dialog-box
  [sk open? policy rv]
  [:div {:style col-style}
   [:div {:style row-wrap-style}
    (for [p closedby-modes]
      ^{:key (name p)}
      [btn-ui/button
       {:skin sk :size :xs :variant (when (= p @policy) :primary)
        :on-click #(reset! policy p)}
       (str ":" (name p))])
    [btn-ui/button {:skin sk :size :sm :on-click #(reset! open? true)}
     "Open Controlled"]]
   (readout-badge sk "Last returnValue" (pr-str @rv))
   [dlg-ui/modal-dialog
    {:dialog/id "sb-ctrl-dlg" :dialog/open? @open? :dialog/closedby @policy
     :dialog/title (str "Policy :" (name @policy))
     :dialog/description "Controlled :dialog/open? without Re-frame."
     :dialog/footer (modal-footer sk)
     :on-close #(do (reset! open? false) (reset! rv %)) :skin sk}
    "Only :any dismisses on backdrop click; :none requires a button."]])

(defn- form-dialog-body
  [sk name-val form-err on-submit on-cancel]
  [:form {:on-submit on-submit :style col-style}
   [ti-ui/text-field
    {:input/id "sb-dlg-name" :input/label "Project name"
     :input/required? true :input/value @name-val
     :on-change #(do (reset! name-val %) (reset! form-err nil)) :skin sk}]
   (when @form-err
     [:p {:role "alert" :style {:margin 0 :color "var(--cc-danger)"}}
      @form-err])
   [:div {:style {:display "flex" :justifyContent "flex-end" :gap "8px"}}
    [btn-ui/button {:skin sk :type "button" :on-click on-cancel} "Cancel"]
    [btn-ui/button {:skin sk :variant :primary :type "submit"} "Save"]]])

(defn- handle-form-submit!
  [nm err saved open? ^js e]
  (.preventDefault e)
  (if (str/blank? @nm)
    (reset! err "Name is required before saving.")
    (do (reset! saved @nm) (reset! open? false))))

(defn- modal-dialog-variants-view
  [props]
  (let [sk (skin-or-default props)]
    (r/with-let [cb-open? (r/atom false) policy (r/atom :any) rv (r/atom "")
                 f-open? (r/atom false) nm (r/atom "") err (r/atom nil)
                 saved (r/atom nil)]
      [:div {:style col-style}
       (closedby-dialog-box sk cb-open? policy rv)
       [:div {:style row-wrap-style}
        [btn-ui/button {:skin sk :variant :tonal :size :sm
                        :on-click #(reset! f-open? true)} "Open Form Dialog"]
        (readout-badge sk "Saved" (pr-str @saved))]
       [dlg-ui/modal-dialog
        {:dialog/id "sb-form-dlg" :dialog/open? @f-open?
         :dialog/title "Create project" :dialog/closedby :closerequest
         :on-close #(reset! f-open? false) :skin sk}
        (form-dialog-body sk nm err
                          #(handle-form-submit! nm err saved f-open? %)
                          #(reset! f-open? false))]])))

(defn- skin-parity-view
  [_props]
  [:div {:style (grid-style 240)}
   (for [skin all-skins]
     ^{:key (name skin)}
     [:div {:style col-style}
      [layout/section-header {:skin skin :title (str ":" (name skin))}]
      [tabs-ui/tabs
       {:tabs/id (str "sb-p-" (name skin))
        :tabs/aria-label (str (name skin) " tabs")
        :tabs/items rich-tabs :skin skin}]])])

(def LayoutAndHeadersStory (bridge/reagent->react layout-headers-view))
(def LayoutPrimitivesStory (bridge/reagent->react layout-primitives-view))
(def ComposedMiniPageStory (bridge/reagent->react composed-mini-page-view))
(def LayoutSkinParityStory (bridge/reagent->react layout-skin-parity-view))
(def SplitViewStory (bridge/reagent->react split-view-view))
(def SplitViewModesStory (bridge/reagent->react split-view-modes-view))
(def TabsAndNavTabsStory (bridge/reagent->react tabs-nav-view))
(def TabsVariantsStory (bridge/reagent->react tabs-variants-view))
(def SidebarStory (bridge/reagent->react sidebar-view))
(def SidebarWorkspaceStory (bridge/reagent->react sidebar-workspace-view))
(def TopBarAndDrawerStory (bridge/reagent->react top-bar-view))
(def TopBarModesStory (bridge/reagent->react top-bar-modes-view))
(def ModalDialogStory (bridge/reagent->react modal-dialog-view))
(def ModalDialogVariantsStory
  (bridge/reagent->react modal-dialog-variants-view))
(def NavigationSkinParityStory (bridge/reagent->react skin-parity-view))
