(ns cljs-components.data-ux-browser-test
  "Real-browser unit tests for data & UX data, content, and UX primitives."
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
            [clojure.test :refer [async deftest is use-fixtures]]
            [re-frame.db :as rf-db]
            [reagent.core :as r]
            [reagent.dom.client :as rdc]))

(defonce ^:private mount-state (atom nil))

(defn- ensure-mount!
  []
  (let [el (or (.getElementById js/document "data-ux-test-mount")
               (let [d (.createElement js/document "div")]
                 (set! (.-id d) "data-ux-test-mount")
                 (.appendChild (.-body js/document) d)
                 d))
        root (or (:root @mount-state) (rdc/create-root el))]
    (reset! mount-state {:el el :root root})
    @mount-state))

(defn- render-sync! [root hiccup]
  (flushSync #(do (rdc/render root hiccup) (r/flush))))

(defn- flush-ui! [f] (flushSync #(do (f) (r/flush))))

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
  (let [{:keys [el root]} (ensure-mount!)
        rows (mapv (fn [i] {:id i :label (str "Row " i)}) (range 10000))]
    (render-sync! root [vl-ui/virtual-list
                        {:virtual-list/items rows :virtual-list/height 200
                         :virtual-list/row-height 25 :virtual-list/overscan 2
                         :virtual-list/key-fn (fn [it _] (:id it))
                         :virtual-list/render-row
                         (fn [it _] [:span (:label it)])
                         :skin :tailwind-md3}])
    (let [mounted (.-length (.querySelectorAll el "[role='listitem']"))]
      (is (pos? mounted))
      (is (< mounted 50)))))

(deftest diff-viewer-and-markdown-xss-test
  (let [{:keys [el root]} (ensure-mount!)]
    (render-sync! root [:div
                        [diff-ui/diff-viewer {:diff/title "a.cljs"
                                              :diff/mode :unified
                                              :diff/old "a\nb" :diff/new "a\nc"
                                              :skin :tailwind-md3}]
                        [md-ui/markdown-view
                         {:markdown/text
                          "[ok](https://clojure.org) [x](javascript:alert(1))"
                          :skin :semantic-css}]])
    (let [links (.querySelectorAll el "a")]
      (is (some? (.querySelector el "[data-slot='marker'][data-state='add']")))
      (is (some? (.querySelector
                  el "[data-slot='marker'][data-state='remove']")))
      (is (= 1 (.-length links)))
      (is (= "https://clojure.org" (.getAttribute (aget links 0) "href"))))))

(deftest stat-kpi-and-chart-table-toggle-test
  (let [{:keys [el root]} (ensure-mount!)]
    (render-sync! root [:div
                        [kpi-ui/stat-kpi {:stat/label "Total" :stat/value "73"
                                          :stat/trend :up :stat/delta "+9"
                                          :skin :tailwind-md3}]
                        [kpi-ui/chart-shell {:chart/title "Growth"
                                             :chart/table-toggle? true
                                             :chart/columns [{:col/key :w
                                                              :col/label "W"}]
                                             :chart/rows [{:w "data"}]
                                             :skin :semantic-css}
                         [:svg {:role "img" :aria-label "Chart"}]]])
    (is (= "up" (.getAttribute (.querySelector el "[data-slot='delta']")
                               "data-state")))
    (flush-ui! #(.click (.querySelector el "[data-slot='toggle-btn']")))
    (is (some? (.querySelector el "table")))))

(defn- context-menu! [el x y]
  (flush-ui!
   #(.dispatchEvent el (js/MouseEvent. "contextmenu"
                                       #js {:bubbles true :cancelable true
                                            :clientX x :clientY y}))))

(deftest context-menu-open-and-outside-dismiss-test
  (async done
    (let [{:keys [el root]} (ensure-mount!)
          items [{:item/id :copy :item/label "Copy"}]]
      (render-sync! root [:div [:button {:id "du-cm-out" :type "button"} "Out"]
                          [cm-ui/context-menu {:menu/id "du-cm"
                                               :menu/items items
                                               :skin :tailwind-md3}
                           [:div "Target"]]])
      (let [t (.querySelector el "[data-slot='target']")
            out (.querySelector el "#du-cm-out")]
        (context-menu! t 24 32)
        (is (= "open" (.getAttribute t "data-state")))
        (js/setTimeout
         (fn []
           (flush-ui! #(.dispatchEvent out (js/Event. "pointerdown"
                                                      #js {:bubbles true})))
           (is (= "closed" (.getAttribute t "data-state")))
           (done)) 20)))))

(deftest toolbar-rtl-roving-test
  (let [{:keys [el root]} (ensure-mount!)
        acted (atom nil)
        items [{:item/id :a :item/label "A"} {:item/id :b :item/label "B"}]]
    (render-sync! root [tb-ui/toolbar {:toolbar/id "du-tb" :toolbar/dir :rtl
                                       :toolbar/items items
                                       :on-action (fn [id _] (reset! acted id))
                                       :skin :tailwind-md3}])
    (let [tb (.querySelector el "[role='toolbar']")
          btns (.querySelectorAll tb "button")]
      (is (= "rtl" (.getAttribute tb "dir")))
      (.focus (aget btns 0))
      (key-down! tb "ArrowLeft")
      (is (= (aget btns 1) (.-activeElement js/document)))
      (flush-ui! #(.click (aget btns 1)))
      (is (= :b @acted)))))

(deftest scroll-area-viewport-test
  (let [{:keys [el root]} (ensure-mount!)]
    (render-sync! root [sa-ui/scroll-area {:scroll/orientation :both
                                           :scroll/max-height "120px"
                                           :skin :semantic-css}
                        [:div "Content"]])
    (is (some? (.querySelector el "[data-slot='viewport']")))))

(deftest form-controller-validation-alert-test
  (let [{:keys [el root]} (ensure-mount!)
        schema [:map [:name [:string {:min 3}]]]]
    (render-sync! root [fc-ui/form-controller
                        {:form/id "du-fc" :form/schema schema
                         :form/initial {:name "a"} :skin :tailwind-md3}
                        (fn [_] [:button {:type "submit"} "Save"])])
    (flush-ui! #(.dispatchEvent (.querySelector el "form")
                                (js/Event. "submit" #js {:bubbles true
                                                         :cancelable true})))
    (is (some? (.querySelector el "[role='alert']")))))

(deftest resizable-split-view-keyboard-test
  (let [{:keys [el root]} (ensure-mount!)
        pct (atom 40)]
    (render-sync! root [sv-ui/split-view {:split/id "du-sv"
                                          :split/resizable? true
                                          :split/pct @pct :split/min-pct 20
                                          :split/max-pct 80
                                          :on-pct-change #(reset! pct %)
                                          :skin :tailwind-md3}
                        [:div "L"] [:div "R"]])
    (key-down! (.querySelector el "[role='separator']") "ArrowRight" true)
    (is (> @pct 40))))
