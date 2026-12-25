(ns cljs-components.p2-browser-test
  "Real-browser unit tests for Wave 7 P2 data, content, and UX primitives."
  (:require ["react-dom" :refer [flushSync]]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.context-menu :as cm-ui]
            [cljs-components.ui.diff-viewer :as diff-ui]
            [cljs-components.ui.form-controller :as fc-ui]
            [cljs-components.ui.markdown-view :as md-ui]
            [cljs-components.ui.scroll-area :as sa-ui]
            [cljs-components.ui.split-view :as sv-ui]
            [cljs-components.ui.stat-kpi :as kpi-ui]
            [cljs-components.ui.toolbar :as tb-ui]
            [cljs-components.ui.virtual-list :as vl-ui]
            [clojure.test :refer [async deftest is testing use-fixtures]]
            [re-frame.db :as rf-db]
            [reagent.core :as r]
            [reagent.dom.client :as rdc]))

(defonce ^:private mount-state (atom nil))

(defn- ensure-mount!
  []
  (let [el (or (.getElementById js/document "p2-test-mount")
               (let [d (.createElement js/document "div")]
                 (set! (.-id d) "p2-test-mount")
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

(defn- key-down!
  ([el k] (key-down! el k false))
  ([el k shift?]
   (flush-ui!
    #(.dispatchEvent el (js/KeyboardEvent. "keydown"
                                           #js {:key k :shiftKey shift?
                                                :bubbles true
                                                :cancelable true})))))

(use-fixtures :each
  {:before #(reset! rf-db/app-db {:host/keep true})
   :after #(when-let [root (:root @mount-state)]
             (render-sync! root [:<>]))})

(deftest virtual-list-windowing-test
  (testing "virtual-list mounts only visible window for 10,000 rows"
    (let [{:keys [el root]} (ensure-mount!)
          rows (mapv (fn [i] {:id i :label (str "Row " i)}) (range 10000))]
      (render-sync!
       root
       [vl-ui/virtual-list
        {:virtual-list/items rows :virtual-list/height 200
         :virtual-list/row-height 25 :virtual-list/overscan 2
         :virtual-list/key-fn (fn [it _] (:id it))
         :virtual-list/render-row (fn [it _] [:span (:label it)])
         :skin :tailwind-md3}])
      (let [mounted (.-length (.querySelectorAll el "[role='listitem']"))]
        (is (pos? mounted))
        (is (< mounted 50))))))

(deftest diff-markdown-kpi-and-chart-test
  (testing "diff markers, markdown XSS block, kpi delta, chart table toggle"
    (let [{:keys [el root]} (ensure-mount!)]
      (render-sync!
       root
       [:div
        [diff-ui/diff-viewer {:diff/title "a.cljs" :diff/mode :unified
                              :diff/old "a\nb" :diff/new "a\nc"
                              :skin :tailwind-md3}]
        [md-ui/markdown-view
         {:markdown/text "[ok](https://clojure.org) [bad](javascript:alert(1))"
          :skin :semantic-css}]
        [kpi-ui/stat-kpi {:stat/label "Total" :stat/value "73"
                          :stat/trend :up :stat/delta "+9"
                          :skin :tailwind-md3}]
        [kpi-ui/chart-shell {:chart/title "Growth"
                             :chart/table-toggle? true
                             :chart/columns [{:col/key :w :col/label "Wave"}]
                             :chart/rows [{:w "W7"}]
                             :skin :semantic-css}
         [:svg {:role "img" :aria-label "Chart"}]]])
      (let [links (.querySelectorAll el "a")]
        (is (= 1 (.-length links)))
        (is (= "https://clojure.org" (.getAttribute (aget links 0) "href")))
        (is (= "up" (.getAttribute (.querySelector el "[data-slot='delta']")
                                   "data-state")))
        (is (some? (.querySelector el "figure")))))))

(deftest context-menu-open-and-outside-dismiss-test
  (testing "context-menu opens on contextmenu event and dismisses outside"
    (async done
      (let [{:keys [el root]} (ensure-mount!)
            items [{:item/id :copy :item/label "Copy"}]]
        (render-sync!
         root
         [:div
          [:button {:id "p2-cm-out" :type "button"} "Out"]
          [cm-ui/context-menu {:menu/id "p2-cm" :menu/items items
                               :skin :tailwind-md3}
           [:div {:id "p2-cm-zone"} "Target"]]])
        (let [target (.querySelector el "[data-slot='target']")
              out (.querySelector el "#p2-cm-out")]
          (flush-ui!
           #(.dispatchEvent target
                            (js/MouseEvent. "contextmenu"
                                            #js {:bubbles true
                                                 :cancelable true
                                                 :clientX 24 :clientY 32})))
          (is (= "open" (.getAttribute target "data-state")))
          (js/setTimeout
           (fn []
             (flush-ui!
              #(.dispatchEvent out (js/Event. "pointerdown"
                                              #js {:bubbles true})))
             (is (= "closed" (.getAttribute target "data-state")))
             (done))
           20))))))

(deftest toolbar-rtl-and-scroll-area-test
  (testing "toolbar exposes role=toolbar and RTL dir; scroll-area viewport"
    (let [{:keys [el root]} (ensure-mount!)
          acted (atom nil)
          items [{:item/id :a :item/label "A"}
                 {:item/id :b :item/label "B"}]]
      (render-sync!
       root
       [:div
        [tb-ui/toolbar {:toolbar/id "p2-tb" :toolbar/dir :rtl
                        :toolbar/items items
                        :on-action (fn [id _] (reset! acted id))
                        :skin :tailwind-md3}]
        [sa-ui/scroll-area {:scroll/orientation :both
                            :scroll/max-height "120px"
                            :skin :semantic-css}
         [:div "Content"]]])
      (let [tb (.querySelector el "[role='toolbar']")
            btns (.querySelectorAll tb "button")]
        (is (= "rtl" (.getAttribute tb "dir")))
        (.focus (aget btns 0))
        (key-down! tb "ArrowLeft")
        (is (= (aget btns 1) (.-activeElement js/document)))
        (is (some? (.querySelector el "[data-slot='viewport']")))))))

(deftest form-controller-and-resizable-split-test
  (testing "form-controller shows Malli alert; split-view updates pct"
    (let [{:keys [el root]} (ensure-mount!)
          pct (atom 40)
          schema [:map [:name [:string {:min 3}]]]]
      (render-sync!
       root
       [:div
        [fc-ui/form-controller
         {:form/id "p2-fc" :form/schema schema :form/initial {:name "a"}
          :skin :tailwind-md3}
         (fn [_] [:button {:type "submit" :id "p2-fc-sub"} "Save"])]
        [sv-ui/split-view {:split/id "p2-sv" :split/resizable? true
                           :split/pct @pct :split/min-pct 20 :split/max-pct 80
                           :on-pct-change #(reset! pct %)
                           :skin :tailwind-md3}
         [:div "L"] [:div "R"]]])
      (let [form (.querySelector el "form")
            sep (.querySelector el "[role='separator']")]
        (flush-ui!
         #(.dispatchEvent form (js/Event. "submit" #js {:bubbles true
                                                        :cancelable true})))
        (is (some? (.querySelector el "[role='alert']")))
        (key-down! sep "ArrowRight" true)
        (is (> @pct 40))))))
