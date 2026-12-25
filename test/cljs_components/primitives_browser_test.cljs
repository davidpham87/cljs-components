(ns cljs-components.primitives-browser-test
  "Real-browser unit tests for core action, form, card, table, display UI."
  (:require ["react-dom" :refer [flushSync]]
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
            [cljs-components.ui.table :as table-ui]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [re-frame.db :as rf-db]
            [reagent.core :as r]
            [reagent.dom.client :as rdc]))

(defonce ^:private mount-state (atom nil))

(defn- ensure-mount!
  []
  (let [el (or (.getElementById js/document "primitives-test-mount")
               (let [d (.createElement js/document "div")]
                 (set! (.-id d) "primitives-test-mount")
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

(deftest button-and-help-link-test
  (testing "button fires click, disabled blocks, help-button sets safe rel"
    (let [{:keys [el root]} (ensure-mount!)
          clicks (atom 0)]
      (render-sync! root
                    [:div
                     [btn-ui/button {:id "b1" :variant :primary
                                     :skin :tailwind-md3
                                     :on-click #(swap! clicks inc)} "Save"]
                     [btn-ui/button {:id "b2" :disabled true
                                     :skin :tailwind-md3
                                     :on-click #(swap! clicks inc)} "Off"]
                     [btn-ui/help-button {:id "h1" :href "https://example.com"
                                          :skin :semantic-css}]])
      (flush-ui! #(.click (.querySelector el "#b1")))
      (flush-ui! #(.click (.querySelector el "#b2")))
      (is (= 1 @clicks))
      (is (= "noopener noreferrer"
             (.getAttribute (.querySelector el "#h1") "rel"))))))

(deftest select-reframe-decodes-keyword-test
  (testing "Re-frame select decodes keyword option and keeps host slice safe"
    (let [{:keys [el root]} (ensure-mount!)]
      (render-sync! root
                    [form-ui/select
                     {:rf/id :prim-sel
                      :select/id "prim-select"
                      :select/label "Mode"
                      :select/value :fast
                      :select/options [{:option/value :fast
                                        :option/label "Fast"}
                                       {:option/value :safe
                                        :option/label "Safe"}]
                      :skin :tailwind-md3}])
      (let [sel-el (.querySelector el "#prim-select")]
        (flush-ui!
         (fn []
           (set! (.-value sel-el) ":safe")
           (.dispatchEvent sel-el (js/Event. "change" #js {:bubbles true}))))
        (is (= :safe (get-in @rf-db/app-db
                             [:cljs-components/state :select :prim-sel
                              :select/value])))
        (is (true? (:host/keep @rf-db/app-db)))))))

(deftest collapsible-card-toggle-test
  (testing "trigger flips aria-expanded and toggles panel hidden state"
    (let [{:keys [el root]} (ensure-mount!)]
      (render-sync! root
                    [card-ui/collapsible-card
                     {:rf/id :prim-card
                      :card/id "prim-c"
                      :card/title "Details"
                      :card/default-expanded? false
                      :skin :semantic-css}
                     [:p "Hidden body"]])
      (let [trig (.querySelector el "[data-slot=\"trigger\"]")
            panel (.querySelector el "#prim-c-panel")]
        (is (= "false" (.getAttribute trig "aria-expanded")))
        (is (true? (.-hidden panel)))
        (flush-ui! #(.click trig))
        (is (= "true" (.getAttribute trig "aria-expanded")))
        (is (false? (.-hidden panel)))))))

(deftest sortable-data-table-aria-test
  (testing "button inside th, exclusive aria-sort, status region updates"
    (let [{:keys [el root]} (ensure-mount!)
          cols [{:col/key :name :col/label "Name" :col/sortable? true}
                {:col/key :score :col/label "Score" :col/sortable? true}]
          rows [{:id 1 :name "Beta" :score 20}
                {:id 2 :name "Alpha" :score 10}]]
      (render-sync! root
                    [table-ui/data-table
                     {:rf/id :prim-tbl
                      :table/caption "Results"
                      :table/columns cols
                      :table/rows rows
                      :table/row-key-fn :id
                      :skin :tailwind-md3}])
      (let [ths (.querySelectorAll el "thead th")
            btn0 (.querySelector (aget ths 0) "button")
            btn1 (.querySelector (aget ths 1) "button")
            status (.querySelector el "[role=\"status\"]")]
        (is (= "Sortable" (.getAttribute btn0 "aria-description")))
        (flush-ui! #(.click btn0))
        (is (= "ascending" (.getAttribute (aget ths 0) "aria-sort")))
        (is (nil? (.getAttribute (aget ths 1) "aria-sort")))
        (is (= "Alpha" (.-textContent (.querySelector el "tbody td"))))
        (is (= "Sorted by Name, ascending, 2 rows" (.-textContent status)))
        (flush-ui! #(.click btn0))
        (is (= "descending" (.getAttribute (aget ths 0) "aria-sort")))
        (is (= "Beta" (.-textContent (.querySelector el "tbody td"))))
        (flush-ui! #(.click btn1))
        (is (nil? (.getAttribute (aget ths 0) "aria-sort")))
        (is (= "ascending" (.getAttribute (aget ths 1) "aria-sort")))))))

(deftest display-primitives-skin-parity-test
  (testing "badge, alert, progress, kv-list, code-pre render in all 3 skins"
    (let [{:keys [el root]} (ensure-mount!)]
      (doseq [skin [:unstyled :semantic-css :tailwind-md3]]
        (render-sync! root
                      [:div
                       [badge-ui/badge {:skin skin :tone :success} "OK"]
                       [alert-ui/alert {:skin skin :alert/tone :danger
                                        :alert/title "Oops"}]
                       [prog-ui/progress-bar {:skin skin :progress/value 40
                                              :progress/max 100
                                              :progress/label "Load"}]
                       [dd/key-value-list {:skin skin :kv/items [["A" "1"]]}]
                       [code-view/code-pre {:skin skin
                                            :code/text "{:k 1}"}]])
        (is (= "alert"
               (.getAttribute (.querySelector el "[data-tone=\"danger\"]")
                              "role")))
        (is (= "40" (.getAttribute (.querySelector el "[role=\"progressbar\"]")
                                   "aria-valuenow")))
        (is (some? (.querySelector el "dl dt")))
        (is (= ":k" (.-textContent
                     (.querySelector el "[data-token=\"keyword\"]"))))))))
