(ns cljs-components.widgets-browser-test
  "Real-browser unit tests for rich inputs, navigation, and widget primitives."
  (:require ["react-dom" :refer [flushSync]]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.accordion :as acc-ui]
            [cljs-components.ui.avatar :as av-ui]
            [cljs-components.ui.breadcrumb :as bc-ui]
            [cljs-components.ui.command :as cmd-ui]
            [cljs-components.ui.date-picker :as dp-ui]
            [cljs-components.ui.inline-edit :as ie-ui]
            [cljs-components.ui.sheet :as sheet-ui]
            [cljs-components.ui.slider :as sl-ui]
            [cljs-components.ui.stepper :as stp-ui]
            [cljs-components.ui.tag-input :as ti-ui]
            [cljs-components.ui.toggle-group :as tg-ui]
            [cljs-components.ui.tree :as tree-ui]
            [clojure.test :refer [deftest is use-fixtures]]
            [re-frame.db :as rf-db]
            [reagent.core :as r]
            [reagent.dom.client :as rdc]))

(defonce ^:private mount-state (atom nil))

(defn- ensure-mount!
  []
  (let [el (or (.getElementById js/document "widgets-test-mount")
               (let [d (.createElement js/document "div")]
                 (set! (.-id d) "widgets-test-mount")
                 (.appendChild (.-body js/document) d)
                 d))
        root (or (:root @mount-state) (rdc/create-root el))]
    (reset! mount-state {:el el :root root})
    @mount-state))

(defn- render-sync! [root hiccup]
  (flushSync #(do (rdc/render root hiccup) (r/flush))))

(defn- flush-ui! [f] (flushSync #(do (f) (r/flush))))

(defn- key-down! [el k]
  (flush-ui!
   #(.dispatchEvent el (js/KeyboardEvent. "keydown"
                                          #js {:key k :bubbles true
                                               :cancelable true}))))

(use-fixtures :each
  {:before #(reset! rf-db/app-db {:host/keep true})
   :after #(when-let [root (:root @mount-state)]
             (render-sync! root [:<>]))})

(deftest accordion-toggle-test
  (let [{:keys [el root]} (ensure-mount!)
        exp (atom #{:a})
        items [{:item/id :a :item/title "One" :item/content "Body 1"}
               {:item/id :b :item/title "Two" :item/content "Body 2"}]]
    (render-sync! root [acc-ui/accordion {:accordion/id "wg-acc"
                                          :accordion/items items
                                          :accordion/collapsible? true
                                          :accordion/expanded @exp
                                          :on-change #(reset! exp %)
                                          :skin :tailwind-md3}])
    (let [triggers (.querySelectorAll el "[data-slot='trigger']")]
      (is (= "true" (.getAttribute (aget triggers 0) "aria-expanded")))
      (flush-ui! #(.click (aget triggers 1)))
      (is (= #{:b} @exp)))))

(deftest breadcrumb-and-avatar-test
  (let [{:keys [el root]} (ensure-mount!)]
    (render-sync! root [:div
                        [bc-ui/breadcrumb
                         {:breadcrumb/items [{:item/label "Home"
                                              :item/href "#"}
                                             {:item/label "Docs"}]
                          :skin :semantic-css}]
                        [av-ui/avatar {:avatar/name "Rich Hickey"
                                       :avatar/status :online
                                       :skin :unstyled}]])
    (is (= "Docs" (.-textContent (.querySelector el "[aria-current='page']"))))
    (is (= "RH" (.-textContent (.querySelector el "[data-slot='fallback']"))))))

(deftest slider-keyboard-test
  (let [{:keys [el root]} (ensure-mount!)
        val-a (atom 50)]
    (render-sync! root [sl-ui/slider {:slider/id "wg-sl" :slider/label "Vol"
                                      :slider/min 0 :slider/max 100
                                      :slider/step 5 :slider/value @val-a
                                      :on-change #(reset! val-a %)
                                      :skin :tailwind-md3}])
    (let [thumb (.querySelector el "[role='slider']")]
      (key-down! thumb "ArrowRight")
      (is (= 55 @val-a))
      (key-down! thumb "End")
      (is (= 100 @val-a)))))

(deftest tag-input-remove-test
  (let [{:keys [el root]} (ensure-mount!)
        tags (atom ["clojure" "aria"])]
    (render-sync! root [ti-ui/tag-input {:tag-input/id "wg-tags"
                                         :tag-input/label "Topics"
                                         :tag-input/tags @tags
                                         :on-change #(reset! tags %)
                                         :skin :semantic-css}])
    (flush-ui! #(.click (.querySelector el "[data-slot='remove-btn']")))
    (is (= ["aria"] @tags))))

(deftest toggle-group-single-test
  (let [{:keys [el root]} (ensure-mount!)
        tg-val (atom :left)
        opts [{:option/value :left :option/label "Left"}
              {:option/value :right :option/label "Right"}]]
    (render-sync! root [tg-ui/toggle-group {:toggle-group/id "wg-tg"
                                            :toggle-group/type :single
                                            :toggle-group/options opts
                                            :toggle-group/value @tg-val
                                            :on-change #(reset! tg-val %)
                                            :skin :tailwind-md3}])
    (flush-ui! #(.click (aget (.querySelectorAll el "[data-slot='item']") 1)))
    (is (= :right @tg-val))))

(defn- set-input-val! [^js el value]
  (let [proto (.-prototype js/HTMLInputElement)
        setter (.-set (js/Object.getOwnPropertyDescriptor proto "value"))]
    (flush-ui! #(do (.call setter el value)
                    (.dispatchEvent el (js/Event. "input"
                                                  #js {:bubbles true}))))))

(deftest inline-edit-cancel-and-commit-test
  (let [{:keys [el root]} (ensure-mount!)
        committed (atom "Title")]
    (render-sync! root [ie-ui/inline-edit {:inline-edit/id "wg-ie"
                                           :inline-edit/value @committed
                                           :on-commit #(reset! committed %)
                                           :skin :tailwind-md3}])
    (flush-ui! #(.click (.querySelector el "[data-slot='trigger']")))
    (key-down! (.querySelector el "input") "Escape")
    (is (= "Title" @committed))
    (flush-ui! #(.click (.querySelector el "[data-slot='trigger']")))
    (let [inp (.querySelector el "input")]
      (set-input-val! inp "Updated")
      (key-down! inp "Enter")
      (is (= "Updated" @committed)))))

(deftest command-palette-and-date-picker-test
  (let [{:keys [el root]} (ensure-mount!)
        dp-val (atom "2026-12-23")
        cmd-items [{:item/id :run :item/label "Run tests"
                    :item/group "Actions"}]]
    (render-sync! root [:div
                        [cmd-ui/command-palette {:command/id "wg-cmd"
                                                 :command/open? false
                                                 :command/items cmd-items
                                                 :skin :tailwind-md3}]
                        [dp-ui/date-picker {:date-picker/id "wg-dp"
                                            :date-picker/inline? true
                                            :date-picker/default-focus
                                            "2026-12-23"
                                            :date-picker/value @dp-val
                                            :on-change #(reset! dp-val %)
                                            :skin :semantic-css}]])
    (is (some? (.querySelector el "dialog")))
    (is (some? (.querySelector el "[role='grid']")))))

(deftest tree-view-expand-and-select-test
  (let [{:keys [el root]} (ensure-mount!)
        selected (atom nil)
        nodes [{:node/id :src :node/label "src"
                :node/children [{:node/id :ui :node/label "ui"}]}]]
    (render-sync! root [tree-ui/tree-view {:tree/id "wg-tree" :tree/nodes nodes
                                           :tree/default-expanded #{}
                                           :on-select #(reset! selected %)
                                           :skin :tailwind-md3}])
    (let [tree (.querySelector el "[role='tree']")]
      (.focus (.querySelector el "[role='treeitem']"))
      (key-down! tree "ArrowRight")
      (is (= 2 (.-length (.querySelectorAll el "[role='treeitem']"))))
      (key-down! tree "Enter")
      (is (some? @selected)))))

(deftest stepper-next-step-test
  (let [{:keys [el root]} (ensure-mount!)
        idx (atom 0)
        steps [{:step/id :s1 :step/label "One"}
               {:step/id :s2 :step/label "Two"}]]
    (render-sync! root [stp-ui/stepper {:stepper/id "wg-stp"
                                        :stepper/steps steps
                                        :stepper/current-idx @idx
                                        :stepper/show-actions? true
                                        :on-change #(reset! idx %)
                                        :skin :tailwind-md3}])
    (is (some? (.querySelector el "[aria-current='step']")))
    (flush-ui! #(.click (.querySelector el "[data-slot='next-btn']")))
    (is (= 1 @idx))))

(deftest sheet-side-attr-test
  (let [{:keys [el root]} (ensure-mount!)]
    (render-sync! root [sheet-ui/sheet {:sheet/id "wg-sheet" :sheet/side :end
                                        :sheet/open? false
                                        :sheet/title "Inspector"
                                        :skin :semantic-css}
                        [:div "Drawer body"]])
    (is (= "end" (.getAttribute (.querySelector el "dialog") "data-side")))))
