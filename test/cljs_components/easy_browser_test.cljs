(ns cljs-components.easy-browser-test
  "Browser tests for cljs-components.easy and unified rf.state retrieval."
  (:require ["react-dom" :refer [flushSync]]
            [cljs-components.easy :as easy]
            [cljs-components.rf.state :as rf-state]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.icons :as icons]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [re-frame.core :as rf]
            [re-frame.db :as rf-db]
            [reagent.core :as r]
            [reagent.dom.client :as rdc]))

(defonce ^:private mount-state (atom nil))

(defn- ensure-mount!
  []
  (let [el (or (.getElementById js/document "easy-test-mount")
               (let [d (.createElement js/document "div")]
                 (set! (.-id d) "easy-test-mount")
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

(def ^:private shared-choices
  [{:id :home :label "Home" :icon [icons/home {:size 14}]}
   {:id :docs :label "Docs" :icon [icons/folder {:size 14}]
    :children [{:id :guide :label "Guide"}
               {:id :api :label "API"}]}])

(defn- q [el sel] (.querySelector el sel))

(defn- set-select!
  [sel-el val]
  (flush-ui! #(do (set! (.-value sel-el) val)
                  (.dispatchEvent sel-el
                                  (js/Event. "change" #js {:bubbles true})))))

(deftest easy-shared-choices-nav-and-select-test
  (testing "same :choices vector drives top-bar, select, radio, and state subs"
    (let [{:keys [el root]} (ensure-mount!)]
      (render-sync! root [:div
                          [easy/top-bar {:id :ez-nav :choices shared-choices
                                         :default-expanded #{:docs}
                                         :skin :tailwind-md3}]
                          [easy/select {:id :ez-sel :label "Section"
                                        :choices shared-choices
                                        :skin :semantic-css}]
                          [easy/radio-group {:id :ez-rad :label "Pick"
                                             :choices shared-choices
                                             :skin :tailwind-md3}]])
      (let [sel-el (q el "#ez-sel")
            opts (.querySelectorAll sel-el "option")]
        (is (= 4 (.-length opts)))
        (is (= "Docs / Guide" (.-textContent (aget opts 2))))
        (set-select! sel-el ":guide")
        (is (= :guide @(rf/subscribe [::rf-state/value :ez-sel])))
        (is (= #{:docs} @(rf/subscribe [::rf-state/expanded :ez-nav])))))))

(deftest easy-tree-drawer-and-batch-values-test
  (testing "easy/top-bar drawer expands and rf.state/::values batches state"
    (let [{:keys [el root]} (ensure-mount!)]
      (render-sync! root [:div
                          [easy/top-bar {:id :ez-tb :choices shared-choices
                                         :skin :semantic-css}]
                          [easy/switch {:id :ez-sw :label "Live"
                                        :skin :tailwind-md3}]
                          [easy/checkbox-group {:id :ez-cb :label "Flags"
                                                :choices [:a :b]
                                                :skin :semantic-css}]])
      (flush-ui! #(.click (q el "button[aria-controls='ez-tb-drawer']")))
      (flush-ui! #(.click (q el "button[aria-controls='ez-tb-group-docs']")))
      (flush-ui! #(.click (aget (.querySelectorAll
                                 el "#ez-tb-group-docs button") 1)))
      (flush-ui! #(.click (q el "[role='switch']")))
      (is (= {:ez-tb :api :ez-sw true :ez-cb []}
             @(rf/subscribe [::rf-state/values [:ez-tb :ez-sw :ez-cb]]))))))

(deftest easy-local-mode-skips-app-db-test
  (testing ":local? true keeps component state out of Re-frame app-db"
    (let [{:keys [el root]} (ensure-mount!)
          picked (atom nil)]
      (render-sync! root [easy/select {:id :ez-loc :local? true :label "Local"
                                       :choices shared-choices
                                       :on-change #(reset! picked %)
                                       :skin :unstyled}])
      (set-select! (q el "#ez-loc") ":api")
      (is (= :api @picked))
      (is (nil? @(rf/subscribe [::rf-state/value :ez-loc])))
      (is (true? (:host/keep @rf-db/app-db))))))
