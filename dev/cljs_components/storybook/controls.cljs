(ns cljs-components.storybook.controls
  "controls Storybook showcases and cohesive Full dogfooded workbench."
  (:require [cljs-components.headless.controls :as h-ctrl]
            [cljs-components.headless.overlay :as h-ov]
            [cljs-components.headless.table :as h-tbl]
            [cljs-components.rf.controls :as rf-ctrl]
            [cljs-components.rf.overlay :as rf-ov]
            [cljs-components.storybook.bridge :as bridge]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.alert :as alert-ui]
            [cljs-components.ui.badge :as badge-ui]
            [cljs-components.ui.button :as btn-ui]
            [cljs-components.ui.code-view :as code-ui]
            [cljs-components.ui.controls :as ctrl-ui]
            [cljs-components.ui.dialog :as dlg-ui]
            [cljs-components.ui.inspector :as insp-ui]
            [cljs-components.ui.navigation :as nav-ui]
            [cljs-components.ui.overlay :as ov-ui]
            [cljs-components.ui.sidebar :as sb-ui]
            [cljs-components.ui.split-view :as sv-ui]
            [cljs-components.ui.table :as tbl-ui]
            [cljs-components.ui.tabs :as tabs-ui]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(def ^:private demo-specs
  [{:control/key :gain :control/type :range :control/label "Gain"
    :control/min 0 :control/max 100 :control/step 5 :control/unit "%"}
   {:control/key :auto-save :control/type :toggle :control/label "Auto-save"}
   {:control/key :preset :control/type :choice :control/label "Preset"
    :control/options [{:value :minimal :label "Minimal"}
                      {:value :balanced :label "Balanced"}
                      {:value :dense :label "Dense"}]}
   {:control/key :title :control/type :text :control/label "View Title"
    :control/helper "Shown in stage header"
    :control/placeholder "Enter title"}])

(def ^:private rich-specs
  [{:control/key :freq :control/type :range :control/label "Frequency"
    :control/min 20 :control/max 2000 :control/step 0.5 :control/unit " Hz"}
   {:control/key :locked :control/type :range :control/label "Locked Limit"
    :control/min 0 :control/max 10 :control/step 1 :control/unit " dB"
    :control/disabled? true}
   {:control/key :bypass :control/type :toggle :control/label "Bypass DSP"
    :control/disabled? true}
   {:control/key :mode :control/type :choice :control/label "Filter Mode"
    :control/disabled? true
    :control/options [{:value :lp :label "Low-pass"}
                      {:value :hp :label "High-pass"}]}
   {:control/key :label :control/type :text :control/label "Channel Label"
    :control/helper "Helper text renders on :text controls."
    :control/placeholder "Main bus"}])

(def ^:private demo-defaults
  {:gain 65 :auto-save true :preset :balanced :title "Signal Lab"})

(def ^:private rich-defaults
  {:freq 440.0 :locked 6 :bypass false :mode :lp :label "Bus A"})

(defn- grid-style
  [min-px gap-px]
  {:display "grid"
   :gridTemplateColumns (str "repeat(auto-fit, minmax(" min-px "px, 1fr))")
   :gap (str gap-px "px")})

(defn- col-style
  [gap-px]
  {:display "flex" :flexDirection "column" :gap (str gap-px "px")})

(defn- controls-reset-banner
  [sk resets]
  (when (pos? resets)
    [alert-ui/alert {:skin sk :alert/tone :success
                     :alert/title "Parameters reset"
                     :alert/description
                     (str "Restored defaults (" resets "x).")}]))

(defn- controls-panel-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    (r/with-let [st (r/atom (h-ctrl/init-state
                             {:controls/id "sb-ctrl-ctrl"
                              :controls/defaults demo-defaults}))
                 resets (r/atom 0)]
      [:div {:style (grid-style 260 16)}
       [:div {:style (col-style 10)}
        [ctrl-ui/controls-panel
         {:controls/id "sb-ctrl-ctrl" :controls/specs demo-specs
          :controls/params (:controls/params @st)
          :on-change-param #(swap! st h-ctrl/set-param %1 %2)
          :on-reset #(do (swap! st h-ctrl/reset-params) (swap! resets inc))
          :skin sk}]
        (controls-reset-banner sk @resets)]
       [insp-ui/edn-inspector
        {:edn/title "Live Params" :edn/value (:controls/params @st)
         :skin sk}]])))

(defn- controls-reframe-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)
        rf-id :sb-ctrl-ctrl-rf
        st @(rf/subscribe [::rf-ctrl/state rf-id])]
    [:div {:style (grid-style 260 16)}
     [:div {:style (col-style 8)}
      [badge-ui/badge {:skin sk :tone :info} "Re-frame Mode (:rf/id)"]
      [ctrl-ui/controls-panel
       {:rf/id rf-id :controls/id "sb-ctrl-rf-ctrl"
        :controls/specs demo-specs :controls/defaults demo-defaults
        :controls/reset-label "Reset RF Slice" :skin sk}]]
     [insp-ui/edn-inspector
      {:edn/title "[:cljs-components/state :controls :sb-ctrl-ctrl-rf]"
       :edn/value (or st {:status :initializing}) :skin sk}]]))

(defn- rich-states-info
  [sk st]
  [:div {:style (col-style 10)}
   [alert-ui/alert
    {:skin sk :alert/tone :info :alert/title "Steps, Units & Disabled"
     :alert/description
     "Fractional step (0.5 Hz) formats decimals; disabled locks edits."}]
   [insp-ui/edn-inspector
    {:edn/title "Rich Control Values" :edn/value (:controls/params st)
     :skin sk}]])

(defn- controls-states-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    (r/with-let [st (r/atom (h-ctrl/init-state
                             {:controls/id "sb-ctrl-rich"
                              :controls/defaults rich-defaults}))]
      [:div {:style (grid-style 260 16)}
       [ctrl-ui/controls-panel
        {:controls/id "sb-ctrl-rich" :controls/specs rich-specs
         :controls/params (:controls/params @st)
         :controls/reset-label "Restore Defaults"
         :on-change-param #(swap! st h-ctrl/set-param %1 %2)
         :on-reset #(swap! st h-ctrl/reset-params) :skin sk}]
       (rich-states-info sk @st)])))

(defn- edn-inspector-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)
        sample {:library :cljs-components
                :waves [:w0 :w1 :w2 :w3 :w4]
                :shards (vec (range 32))
                :nested {:a {:b {:c {:d {:e :deep}}}}}}]
    [insp-ui/edn-inspector
     {:edn/title "Bounded EDN Snapshot" :edn/value sample
      :edn/max-items 8 :edn/preview-items 6 :edn/max-depth 5 :skin sk}]))

(defn- edn-depth-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)
        tree {:root {:layer-1 {:layer-2 {:layer-3 {:layer-4 {:leaf 42}}}}}}]
    [:div {:style (grid-style 260 16)}
     [insp-ui/edn-inspector
      {:edn/title "Shallow (max-depth 2)" :edn/value tree
       :edn/max-depth 2 :edn/margin 40 :skin sk}]
     [insp-ui/edn-inspector
      {:edn/title "Deep (max-depth 8)" :edn/value tree
       :edn/max-depth 8 :edn/margin 48 :skin sk}]]))

(defn- edn-types-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)
        diverse {:keyword :cljs/components :string "hello world"
                 :int 42 :float 3.14159 :bools [true false] :nil-val nil
                 :symbol 'alpha/beta :set #{:read :write :exec}
                 :empty {:vec [] :map {} :set #{}}}]
    [insp-ui/edn-inspector
     {:edn/title "Diverse Clojure Types" :edn/value diverse
      :edn/max-items 12 :edn/preview-items 10 :edn/max-depth 6 :skin sk}]))

(defn- edn-stress-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)
        big-map (into {} (map (fn [i] [(keyword (str "k" i)) i]) (range 40)))
        payload {:items (vec (range 250))
                 :tags (set (map #(keyword (str "t" %)) (range 30)))
                 :matrix big-map
                 :deep (reduce (fn [acc k] {k acc}) :core (range 12))}]
    [:div {:style (grid-style 260 16)}
     [insp-ui/edn-inspector
      {:edn/title "Strict (max 4, preview 2, depth 3)" :edn/value payload
       :edn/max-items 4 :edn/preview-items 2 :edn/max-depth 3 :skin sk}]
     [insp-ui/edn-inspector
      {:edn/title "Balanced (max 8, preview 5, depth 5)" :edn/value payload
       :edn/max-items 8 :edn/preview-items 5 :edn/max-depth 5 :skin sk}]]))

(defn- gain-meter
  [gain]
  [:div {:style {:height "10px" :borderRadius "999px"
                 :background "var(--cc-surface-high)" :overflow "hidden"}}
   [:div {:style {:width (str gain "%") :height "100%"
                  :background "var(--cc-primary)"}}]])

(defn- stage-canvas
  [sk mode paused? ctrl-open? params]
  (let [gain (:gain params 65)
        bg (if paused? "var(--cc-surface-high)" "var(--cc-surface)")]
    [:div {:style (merge (col-style 10)
                         {:border "1px solid var(--cc-border-subtle)"
                          :borderRadius "12px" :padding "18px" :background bg
                          :minHeight "150px"})}
     [:div {:style {:display "flex" :flexWrap "wrap" :gap "8px"}}
      [badge-ui/badge {:skin sk :tone :info} (str "mode: " (name mode))]
      [badge-ui/badge {:skin sk :tone (if paused? :warning :success)}
       (if paused? "paused" "live")]
      [badge-ui/badge {:skin sk} (if ctrl-open? "drawer: open" "drawer: shut")]]
     [:div {:style {:fontWeight "700" :fontSize "15px"}}
      (or (:title params) "Signal Lab Stage")]
     (gain-meter gain)
     [:div {:style {:fontSize "12px" :color "var(--cc-text-secondary)"}}
      (str "Gain " gain "% | Preset " (name (:preset params :balanced))
           " | Press Escape to exit to :normal.")]]))

(defn- overlay-mode-bar
  [sk rf-id ov-props mode]
  [:div {:style {:display "flex" :flexWrap "wrap" :gap "6px"}}
   (for [m [:normal :theater :fullscreen]]
     ^{:key (name m)}
     [btn-ui/button
      {:skin sk :size :xs :variant (if (= mode m) :primary :tonal)
       :on-click #(rf/dispatch-sync [::rf-ov/set-stage-mode rf-id m ov-props])}
      (str ":" (name m))])
   [btn-ui/button
    {:skin sk :size :xs
     :on-click #(rf/dispatch-sync [::rf-ov/toggle-controls rf-id ov-props])}
    "Toggle Drawer"]])

(defn- attach-esc-listener!
  [rf-id ov-props]
  (let [handler (fn [^js e]
                  (when (= "Escape" (.-key e))
                    (rf/dispatch-sync
                     [::rf-ov/set-stage-mode rf-id :normal ov-props])))]
    (.addEventListener js/window "keydown" handler)
    handler))

(defn- make-ov-props
  [sk rf-id]
  {:rf/id rf-id :overlay/id (name rf-id)
   :overlay/stage-mode :normal :overlay/controls-open? true
   :overlay/title "Stage Controls"
   :controls/id (str (name rf-id) "-ctrl")
   :controls/specs (take 3 demo-specs)
   :controls/defaults demo-defaults :skin sk})

(defn- overlay-reframe-inner
  [sk rf-id]
  (let [ov-props (make-ov-props sk rf-id)]
    (r/with-let [p-atom (r/atom (h-ctrl/init-state
                                 {:controls/id (str (name rf-id) "-c")
                                  :controls/defaults demo-defaults}))
                 esc-fn (attach-esc-listener! rf-id ov-props)]
      (let [st (or @(rf/subscribe [::rf-ov/state rf-id])
                   (h-ov/init-state ov-props))
            params (:controls/params @p-atom)
            cur-props (assoc ov-props :controls/params params
                             :on-change-param #(swap! p-atom h-ctrl/set-param
                                                      %1 %2)
                             :on-reset #(swap! p-atom h-ctrl/reset-params))]
        [:div {:style (col-style 12)}
         (overlay-mode-bar sk rf-id cur-props (:overlay/stage-mode st))
         (stage-canvas sk (:overlay/stage-mode st) (:overlay/paused? st)
                       (:overlay/controls-open? st) params)
         [ov-ui/fullscreen-overlay cur-props]])
      (finally (.removeEventListener js/window "keydown" esc-fn)))))

(defn- overlay-view
  [{:keys [skin]}]
  [overlay-reframe-inner (or skin :tailwind-md3) :sb-ctrl-ov-main])

(defn- overlay-reframe-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)
        rf-id :sb-ctrl-ov-rf
        st @(rf/subscribe [::rf-ov/state rf-id])]
    [:div {:style (grid-style 260 16)}
     [overlay-reframe-inner sk rf-id]
     [insp-ui/edn-inspector
      {:edn/title "[:cljs-components/state :overlay :sb-ctrl-ov-rf]"
       :edn/value (or st {:overlay/stage-mode :normal}) :skin sk}]]))

(defn- overlay-skin-parity-view
  [_props]
  [:div {:style (grid-style 240 16)}
   (for [sk [:tailwind-md3 :semantic-css :unstyled]]
     ^{:key (name sk)}
     [:div {:style (merge (col-style 8)
                          {:border "1px solid var(--cc-border-subtle)"
                           :borderRadius "10px" :padding "12px"})}
      [badge-ui/badge {:skin sk :tone :info} (str ":" (name sk))]
      [ov-ui/fullscreen-overlay
       {:overlay/id (str "sb-ctrl-ov-p-" (name sk))
        :overlay/stage-mode :normal :overlay/title (name sk)
        :controls/specs (take 2 demo-specs)
        :controls/defaults demo-defaults :skin sk}]])])

(defn- wb-cols
  [sk]
  [{:col/key :id :col/label "Wave" :col/sortable? true}
   {:col/key :component :col/label "Component" :col/sortable? true}
   {:col/key :status :col/label "Status" :col/sortable? true
    :col/render (fn [row]
                  [badge-ui/badge {:skin sk :tone (:tone row)}
                   (:status row)])}
   {:col/key :tests :col/label "Checks" :col/sortable? true}])

(def ^:private wb-rows
  [{:id "W0" :component "theme / style" :status "ready"
    :tone :success :tests 12}
   {:id "W1" :component "text-field / code-input" :status "ready"
    :tone :success :tests 24}
   {:id "W2" :component "data-table / alert" :status "ready"
    :tone :success :tests 19}
   {:id "W3" :component "tabs / split-view" :status "review"
    :tone :warning :tests 16}
   {:id "W4" :component "controls / overlay" :status "active"
    :tone :info :tests 14}])

(defn- wb-table-pane
  [sk sort-st]
  [tbl-ui/data-table
   {:table/caption "Wave Component Inventory"
    :table/columns (wb-cols sk) :table/rows wb-rows :table/row-key-fn :id
    :table/sort-state @sort-st :on-sort #(swap! sort-st h-tbl/toggle-sort %)
    :skin sk}])

(defn- wb-state-tab
  [sk ctrl-st sort-st]
  [:div {:style (col-style 10)}
   [insp-ui/edn-inspector
    {:edn/title "Current State" :edn/value (:controls/params @ctrl-st)
     :skin sk}]
   [code-ui/code-pre
    {:code/format :edn :aria-label "Sample usage snippet" :skin sk
     :code/text (pr-str {:controls/params (:controls/params @ctrl-st)
                         :sort @sort-st})}]])

(defn- wb-right-tabs
  [sk ctrl-st sort-st]
  [tabs-ui/tabs
   {:tabs/id "sb-wb-tabs" :tabs/aria-label "Workbench inspector tabs"
    :skin sk
    :tabs/items
    [{:tab/id :state :tab/label "Live EDN"
      :tab/content (wb-state-tab sk ctrl-st sort-st)}
     {:tab/id :inventory :tab/label "Inventory"
      :tab/content (wb-table-pane sk sort-st)}
     {:tab/id :specs :tab/label "Specs"
      :tab/content [insp-ui/edn-inspector
                    {:edn/title "Control Specs" :edn/value demo-specs
                     :skin sk}]}]}])

(defn- wb-left-pane
  [sk nav-id ctrl-st]
  (if (= @nav-id :overlay)
    [:div {:style (col-style 10)}
     (stage-canvas sk :normal false false (:controls/params @ctrl-st))
     [ov-ui/fullscreen-overlay
      {:overlay/id "sb-wb-ov" :overlay/stage-mode :normal
       :overlay/title "Quick Overlay" :controls/specs (take 2 demo-specs)
       :controls/defaults demo-defaults :skin sk}]]
    [:div {:style (col-style 10)}
     [alert-ui/alert {:skin sk :alert/tone :info
                      :alert/title "Full Dogfood"
                      :alert/description "Edit controls to update live EDN."}]
     [ctrl-ui/controls-panel
      {:controls/id "sb-wb-ctrl" :controls/specs demo-specs
       :controls/params (:controls/params @ctrl-st)
       :on-change-param #(swap! ctrl-st h-ctrl/set-param %1 %2)
       :on-reset #(swap! ctrl-st h-ctrl/reset-params) :skin sk}]]))

(def ^:private workbench-sections
  [{:nav/id :params :nav/label "Parameters" :nav/badge "4"}
   {:nav/id :overlay :nav/label "Overlay" :nav/badge "fs"}])

(defn- wb-dialog
  [sk open?]
  [dlg-ui/modal-dialog
   {:dialog/id "sb-wb-dlg" :dialog/open? @open?
    :dialog/title "About Workbench"
    :dialog/description "Composed from Full Reagent components."
    :dialog/closedby :any :on-close #(reset! open? false)
    :dialog/footer
    [:div {:style {:display "flex" :gap "8px" :justifyContent "flex-end"}}
     [btn-ui/button {:skin sk :size :sm
                     :on-click #(reset! open? false)} "Close"]]
    :skin sk}
   [:p "Switch sidebar views, sort the inventory tab, and inspect live EDN."]])

(defn- wb-body
  [sk nav-id ctrl-st sort-st]
  [:div {:style {:display "grid" :gridTemplateColumns "200px 1fr"
                 :gap "14px" :minHeight "300px"}}
   [sb-ui/sidebar {:nav/aria-label "Workbench sections"
                   :nav/items workbench-sections :nav/active-id @nav-id
                   :on-select #(reset! nav-id %) :skin sk}]
   [sv-ui/split-view
    {:split/id "sb-wb-split" :split/ratio :1-1
     :split/left-label "Controls" :split/right-label "Inspector" :skin sk}
    (wb-left-pane sk nav-id ctrl-st)
    (wb-right-tabs sk ctrl-st sort-st)]])

(defn- wb-top-bar
  [sk nav-id dlg-open?]
  [nav-ui/top-bar
   {:nav/id "sb-wb-top" :nav/brand "cljs-components Workbench"
    :nav/items workbench-sections :nav/active-id @nav-id
    :on-select #(reset! nav-id %)
    :nav/actions [btn-ui/button {:skin sk :size :xs :variant :tonal
                                 :on-click #(reset! dlg-open? true)}
                  "About"]
    :skin sk}])

(defn- dogfood-workbench-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    (r/with-let [nav-id (r/atom :params)
                 ctrl-st (r/atom (h-ctrl/init-state
                                  {:controls/id "sb-wb-ctrl"
                                   :controls/defaults demo-defaults}))
                 sort-st (r/atom (h-tbl/init-sort {:sort/key :id
                                                   :sort/dir :asc}))
                 dlg-open? (r/atom false)]
      [:div {:style (col-style 12)}
       (wb-top-bar sk nav-id dlg-open?)
       (wb-body sk nav-id ctrl-st sort-st)
       (wb-dialog sk dlg-open?)])))

(defn- skin-parity-view
  [_props]
  [:div {:style (grid-style 240 16)}
   (for [skin [:tailwind-md3 :semantic-css :unstyled]]
     ^{:key (name skin)}
     [ctrl-ui/controls-panel
      {:controls/id (str "sb-ctrl-p-" (name skin))
       :controls/specs (take 2 demo-specs)
       :controls/defaults demo-defaults
       :controls/reset-label (str "Reset :" (name skin))
       :skin skin}])])

(def ControlsPanelStory (bridge/reagent->react controls-panel-view))
(def ControlsReframeStory (bridge/reagent->react controls-reframe-view))
(def ControlsStatesStory (bridge/reagent->react controls-states-view))
(def EdnInspectorStory (bridge/reagent->react edn-inspector-view))
(def EdnInspectorDepthStory (bridge/reagent->react edn-depth-view))
(def EdnInspectorTypesStory (bridge/reagent->react edn-types-view))
(def EdnInspectorStressStory (bridge/reagent->react edn-stress-view))
(def FullscreenOverlayStory (bridge/reagent->react overlay-view))
(def OverlayReframeStory (bridge/reagent->react overlay-reframe-view))
(def OverlaySkinParityStory (bridge/reagent->react overlay-skin-parity-view))
(def DogfoodWorkbenchStory (bridge/reagent->react dogfood-workbench-view))
(def ControlsSkinParityStory (bridge/reagent->react skin-parity-view))
