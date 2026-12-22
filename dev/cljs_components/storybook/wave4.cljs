(ns cljs-components.storybook.wave4
  "Wave 4 Storybook showcase and dogfooded component workbench."
  (:require [cljs-components.headless.controls :as h-ctrl]
            [cljs-components.storybook.bridge :as bridge]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.controls :as ctrl-ui]
            [cljs-components.ui.inspector :as insp-ui]
            [cljs-components.ui.overlay :as ov-ui]
            [cljs-components.ui.sidebar :as sb-ui]
            [cljs-components.ui.split-view :as sv-ui]
            [cljs-components.ui.tabs :as tabs-ui]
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
    :control/placeholder "Enter title"}])

(def ^:private demo-defaults
  {:gain 65 :auto-save true :preset :balanced :title "Signal Lab"})

(defn- controls-panel-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    (r/with-let [st (r/atom (h-ctrl/init-state
                             {:controls/id "sb-w4-ctrl"
                              :controls/defaults demo-defaults}))]
      [:div {:style {:display "grid"
                     :gridTemplateColumns "repeat(auto-fit, minmax(260px, 1fr))"
                     :gap "16px"}}
       [ctrl-ui/controls-panel
        {:controls/id "sb-w4-ctrl"
         :controls/specs demo-specs
         :controls/params (:controls/params @st)
         :on-change-param #(swap! st h-ctrl/set-param %1 %2)
         :on-reset #(swap! st h-ctrl/reset-params)
         :skin sk}]
       [insp-ui/edn-inspector
        {:edn/title "Live Params"
         :edn/value (:controls/params @st)
         :skin sk}]])))

(defn- edn-inspector-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)
        sample {:library :cljs-components
                :waves [:w0 :w1 :w2 :w3 :w4]
                :shards (vec (range 32))
                :nested {:a {:b {:c {:d {:e :deep}}}}}}]
    [insp-ui/edn-inspector
     {:edn/title "Bounded EDN Snapshot"
      :edn/value sample
      :edn/max-items 8
      :edn/preview-items 6
      :edn/max-depth 5
      :skin sk}]))

(defn- overlay-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [ov-ui/fullscreen-overlay
     {:overlay/id "sb-w4-ov"
      :overlay/stage-mode :theater
      :overlay/controls-open? true
      :overlay/title "Stage Controls"
      :controls/id "sb-w4-ov-ctrl"
      :controls/specs (take 3 demo-specs)
      :controls/defaults demo-defaults
      :skin sk}]))

(defn- workbench-right
  [sk st]
  [tabs-ui/tabs
   {:tabs/id "sb-wb-tabs"
    :tabs/aria-label "Workbench inspector tabs"
    :skin sk
    :tabs/items
    [{:tab/id :state :tab/label "Live EDN"
      :tab/content [insp-ui/edn-inspector
                    {:edn/title "Current State"
                     :edn/value (:controls/params @st)
                     :skin sk}]}
     {:tab/id :specs :tab/label "Control Specs"
      :tab/content [insp-ui/edn-inspector
                    {:edn/title "Specs"
                     :edn/value demo-specs
                     :skin sk}]}]}])

(defn- workbench-left
  [sk nav-id st]
  (if (= @nav-id :overlay)
    [ov-ui/fullscreen-overlay
     {:overlay/id "sb-wb-ov" :overlay/title "Quick Overlay"
      :controls/specs (take 2 demo-specs)
      :controls/defaults demo-defaults :skin sk}]
    [ctrl-ui/controls-panel
     {:controls/id "sb-wb-ctrl" :controls/specs demo-specs
      :controls/params (:controls/params @st)
      :on-change-param #(swap! st h-ctrl/set-param %1 %2)
      :on-reset #(swap! st h-ctrl/reset-params) :skin sk}]))

(def ^:private workbench-sections
  [{:nav/id :params :nav/label "Parameters"}
   {:nav/id :overlay :nav/label "Overlay"}])

(defn- dogfood-workbench-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    (r/with-let [nav-id (r/atom :params)
                 st (r/atom (h-ctrl/init-state
                             {:controls/id "sb-wb-ctrl"
                              :controls/defaults demo-defaults}))]
      [:div {:style {:display "grid" :gridTemplateColumns "200px 1fr"
                     :gap "16px" :minHeight "320px"}}
       [sb-ui/sidebar {:nav/aria-label "Workbench sections"
                       :nav/items workbench-sections
                       :nav/active-id @nav-id
                       :on-select #(reset! nav-id %) :skin sk}]
       [sv-ui/split-view
        {:split/id "sb-wb-split" :split/ratio :1-1
         :split/left-label "Controls" :split/right-label "Inspector" :skin sk}
        (workbench-left sk nav-id st)
        (workbench-right sk st)]])))

(defn- skin-parity-view
  [_props]
  [:div {:style {:display "grid"
                 :gridTemplateColumns "repeat(auto-fit, minmax(240px, 1fr))"
                 :gap "16px"}}
   (for [skin [:tailwind-md3 :semantic-css :unstyled]]
     ^{:key (name skin)}
     [ctrl-ui/controls-panel
      {:controls/id (str "sb-w4-p-" (name skin))
       :controls/specs (take 2 demo-specs)
       :controls/defaults demo-defaults
       :controls/reset-label (str "Reset :" (name skin))
       :skin skin}])])

(def ControlsPanelStory (bridge/reagent->react controls-panel-view))
(def EdnInspectorStory (bridge/reagent->react edn-inspector-view))
(def FullscreenOverlayStory (bridge/reagent->react overlay-view))
(def DogfoodWorkbenchStory (bridge/reagent->react dogfood-workbench-view))
(def Wave4SkinParityStory (bridge/reagent->react skin-parity-view))
