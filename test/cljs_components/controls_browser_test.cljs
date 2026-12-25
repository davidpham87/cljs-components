(ns cljs-components.controls-browser-test
  "Real-browser unit tests for controls controls, inspector, and overlay."
  (:require ["react-dom" :refer [flushSync]]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.controls :as ctrl-ui]
            [cljs-components.ui.inspector :as insp-ui]
            [cljs-components.ui.overlay :as ov-ui]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [re-frame.db :as rf-db]
            [reagent.core :as r]
            [reagent.dom.client :as rdc]))

(defonce ^:private mount-state (atom nil))

(defn- ensure-mount!
  []
  (let [el (or (.getElementById js/document "controls-test-mount")
               (let [d (.createElement js/document "div")]
                 (set! (.-id d) "controls-test-mount")
                 (.appendChild (.-body js/document) d)
                 d))
        root (or (:root @mount-state) (rdc/create-root el))]
    (reset! mount-state {:el el :root root})
    @mount-state))

(defn- render-sync!
  [root hiccup]
  (flushSync #(do (rdc/render root hiccup) (r/flush))))

(defn- flush-ui!
  [f]
  (flushSync #(do (f) (r/flush))))

(use-fixtures :each
  {:before #(reset! rf-db/app-db {:host/keep true})
   :after #(when-let [root (:root @mount-state)]
             (render-sync! root [:<>]))})

(def ^:private sample-specs
  [{:control/key :gain :control/type :range :control/label "Gain"
    :control/min 0 :control/max 10 :control/step 1 :control/unit "dB"}
   {:control/key :enabled :control/type :toggle :control/label "Active"}
   {:control/key :mode :control/type :choice :control/label "Mode"
    :control/options [{:value :fast :label "Fast"}
                      {:value :safe :label "Safe"}]}
   {:control/key :tag :control/type :text :control/label "Tag"
    :control/placeholder "label"}])

(deftest controls-panel-reframe-and-reset-test
  (testing "controls-panel drives range/toggle/choice/text and resets cleanly"
    (let [{:keys [el root]} (ensure-mount!)
          defaults {:gain 2 :enabled false :mode :fast :tag "v1"}]
      (render-sync! root
                    [ctrl-ui/controls-panel
                     {:rf/id :ctrl-ctrl
                      :controls/id "ctrl-c"
                      :controls/specs sample-specs
                      :controls/defaults defaults
                      :skin :tailwind-md3}])
      (let [range-el (.querySelector el "#ctrl-c-p-gain")
            chk-el (.querySelector el "#ctrl-c-p-enabled")
            safe-btn (aget (.querySelectorAll el "[role='group'] button") 1)]
        (is (= "2dB" (.getAttribute range-el "aria-valuetext")))
        (flush-ui! #(.click chk-el))
        (flush-ui! #(.click safe-btn))
        (is (= true (get-in @rf-db/app-db
                            [:cljs-components/state :controls :ctrl-ctrl
                             :controls/params :enabled])))
        (is (= :safe (get-in @rf-db/app-db
                             [:cljs-components/state :controls :ctrl-ctrl
                              :controls/params :mode])))
        (flush-ui! #(.click (.querySelector el "[data-slot='reset-btn']")))
        (is (= defaults (get-in @rf-db/app-db
                                [:cljs-components/state :controls :ctrl-ctrl
                                 :controls/params])))
        (is (true? (:host/keep @rf-db/app-db)))))))

(deftest edn-inspector-bounded-tokens-test
  (testing "edn-inspector bounds big vectors and emits syntax token spans"
    (let [{:keys [el root]} (ensure-mount!)]
      (render-sync! root
                    [insp-ui/edn-inspector
                     {:edn/title "State"
                      :edn/value {:items (vec (range 25))}
                      :skin :semantic-css}])
      (let [txt (.-textContent el)
            tokens (.querySelectorAll el "[data-token]")]
        (is (str/includes? txt ":edn/omitted"))
        (is (pos? (.-length tokens)))))))

(deftest fullscreen-overlay-flow-test
  (testing "overlay transitions :normal -> :theater -> controls -> exit"
    (let [{:keys [el root]} (ensure-mount!)]
      (render-sync! root
                    [ov-ui/fullscreen-overlay
                     {:rf/id :ctrl-ov
                      :overlay/id "ctrl-o"
                      :overlay/title "Stage"
                      :controls/specs (take 2 sample-specs)
                      :controls/defaults {:gain 5 :enabled true}
                      :skin :tailwind-md3}])
      (flush-ui! #(.click (.querySelector
                           el "button[aria-label='Fill window']")))
      (is (= "theater" (.getAttribute (.querySelector el "[data-stage-mode]")
                                      "data-stage-mode")))
      (flush-ui!
       #(.click (.querySelector
                 el "button[aria-controls='ctrl-o-controls-drawer']")))
      (is (some? (.querySelector el "#ctrl-o-controls-drawer")))
      (flush-ui! #(.click (.querySelector el
                                          "button[aria-label='Pause']")))
      (is (= true (get-in @rf-db/app-db
                          [:cljs-components/state :overlay :ctrl-ov
                           :overlay/paused?])))
      (flush-ui!
       #(.click (.querySelector el "button[aria-label='Exit fullscreen']")))
      (is (= "normal" (.getAttribute (.querySelector el "[data-stage-mode]")
                                     "data-stage-mode")))
      (is (nil? (.querySelector el "#ctrl-o-controls-drawer"))))))

(deftest controls-skin-parity-test
  (testing "controls-panel renders cleanly across all 3 built-in skins"
    (let [{:keys [el root]} (ensure-mount!)]
      (render-sync! root
                    [:div
                     [ctrl-ui/controls-panel
                      {:controls/id "u" :controls/specs (take 2 sample-specs)
                       :skin :unstyled}]
                     [ctrl-ui/controls-panel
                      {:controls/id "s" :controls/specs (take 2 sample-specs)
                       :skin :semantic-css}]
                     [ctrl-ui/controls-panel
                      {:controls/id "t" :controls/specs (take 2 sample-specs)
                       :skin :tailwind-md3}]])
      (let [roots (.querySelectorAll el "[data-slot='root']")]
        (is (>= (.-length roots) 3))
        (is (= "" (.-className (aget roots 0))))
        (is (pos? (.-length (.-className (aget roots 2)))))))))
