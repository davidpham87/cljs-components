(ns cljs-components.storybook.data-content
  "Storybook showcases for data virtual-list, diff, markdown, KPI."
  (:require [cljs-components.storybook.bridge :as bridge]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.button :as btn-ui]
            [cljs-components.ui.diff-viewer :as diff-ui]
            [cljs-components.ui.markdown-view :as md-ui]
            [cljs-components.ui.stat-kpi :as kpi-ui]
            [cljs-components.ui.virtual-list :as vl-ui]
            [reagent.core :as r]))

(def ^:private all-skins [:tailwind-md3 :semantic-css :unstyled])

(def ^:private ten-k-items
  (mapv (fn [i]
          {:id i
           :name (str "Row #" (inc i))
           :group (nth ["core" "forms" "overlays" "data"] (mod i 4))
           :latency (str (+ 5 (mod (* i 7) 40)) " ms")})
        (range 10000)))

(def ^:private diff-old-text
  (str "(defn greet [name]\n"
       "  (str \"Hello, \" name))\n"
       "\n"
       "(def config {:mode :dev\n"
       "             :timeout 1000})\n"))

(def ^:private diff-new-text
  (str "(defn greet [name]\n"
       "  (str \"Hello, \" name \"!\"))\n"
       "\n"
       "(def config {:mode :prod\n"
       "             :timeout 3000\n"
       "             :retries 2})\n"))

(def ^:private sample-markdown
  (str "# Release v2.0\n\n"
       "Built with **pure AST rendering** and *zero* raw HTML injection.\n\n"
       "> Simplicity is prerequisite for reliability.\n\n"
       "- Windowed `virtual-list` for 10,000+ rows\n"
       "- Safe [Clojure docs](https://clojure.org) link\n"
       "- Blocked [XSS attempt](javascript:alert(1)) renders plain text\n\n"
       "```clojure\n"
       "(defn pure-fn [x]\n"
       "  {:value x :status :ok})\n"
       "```\n\n"
       "| Layer | Scope | Purity |\n"
       "| --- | --- | --- |\n"
       "| Headless | .cljc | Pure |\n"
       "| UI | .cljs | Thin |\n"))

(def ^:private chart-columns
  [{:col/key :wave :col/label "Wave"}
   {:col/key :components :col/label "Components"}
   {:col/key :tests :col/label "Tests"}])

(def ^:private chart-rows
  [{:wave "W4" :components 28 :tests 42}
   {:wave "W5" :components 52 :tests 78}
   {:wave "W6" :components 64 :tests 109}
   {:wave "W7" :components 73 :tests 125}])

(defn- vstack
  [gap & children]
  (into [:div {:style {:display "flex" :flexDirection "column"
                       :gap (str gap "px")}}]
        children))

(defn- hrow
  [& children]
  (into [:div {:style {:display "flex" :flexWrap "wrap"
                       :gap "10px" :alignItems "center"}}]
        children))

(defn- lbl
  [text]
  [:div {:style {:fontSize "11px" :fontWeight "700" :opacity "0.75"
                 :textTransform "uppercase" :letterSpacing "0.04em"}}
   text])

(defn- readout
  [label val]
  [:div {:style {:fontSize "12px" :fontFamily "monospace" :opacity "0.85"}}
   (str label ": " val)])

(defn- render-vl-row
  [item _idx]
  [:div {:style {:display "flex" :justifyContent "space-between"
                 :alignItems "center" :padding "0 12px" :height "100%"
                 :fontSize "12px" :fontFamily "monospace"}}
   [:span (:name item)]
   [:span {:style {:opacity "0.7"}} (:group item)]
   [:span (:latency item)]])

(defn- attach-capture-scroll!
  [wrap-el scroll-top listener-atom]
  (when-let [{:keys [el fn-ref]} @listener-atom]
    (when el (.removeEventListener ^js el "scroll" fn-ref true))
    (reset! listener-atom nil))
  (when wrap-el
    (let [h (fn [^js e]
              (when-let [t (.-target e)]
                (when (number? (.-scrollTop t))
                  (reset! scroll-top (Math/round (.-scrollTop t))))))]
      (.addEventListener ^js wrap-el "scroll" h true)
      (reset! listener-atom {:el wrap-el :fn-ref h}))))

(defn- virtual-list-view
  [{:keys [skin]}]
  (r/with-let [scroll-top (r/atom 0)
               listener-atom (atom nil)
               ref-fn #(attach-capture-scroll! % scroll-top listener-atom)]
    (let [sk (or skin :tailwind-md3)
          est-row (int (/ @scroll-top 36))]
      [vstack 10
       [lbl "10,000 fixed-height rows (passive scroll + overscan)"]
       [hrow
        [readout "Scroll offset" (str @scroll-top " px")]
        [readout "Top visible row" (str "#" (inc est-row))]]
       [:div {:ref ref-fn}
        [vl-ui/virtual-list
         {:skin sk :virtual-list/items ten-k-items
          :virtual-list/height 288 :virtual-list/row-height 36
          :virtual-list/overscan 6
          :virtual-list/key-fn (fn [it _] (:id it))
          :virtual-list/render-row render-vl-row}]]])
    (finally (attach-capture-scroll! nil scroll-top listener-atom))))

(defn- diff-viewer-view
  [{:keys [skin]}]
  (r/with-let [mode (r/atom :unified)]
    (let [sk (or skin :tailwind-md3)]
      [vstack 12
       [lbl "Unified vs Split side-by-side diff viewer"]
       [hrow
        [btn-ui/button {:skin sk :size :xs
                        :variant (if (= :unified @mode) :primary :tonal)
                        :on-click #(reset! mode :unified)} "Unified"]
        [btn-ui/button {:skin sk :size :xs
                        :variant (if (= :split @mode) :primary :tonal)
                        :on-click #(reset! mode :split)} "Split"]
        [readout "Mode" (name @mode)]]
       [diff-ui/diff-viewer
        {:skin sk :diff/title "config.cljs" :diff/mode @mode
         :diff/old diff-old-text :diff/new diff-new-text
         :diff/show-line-numbers? true}]])))

(defn- markdown-view-demo
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [vstack 10
     [lbl "Pure AST Markdown (zero raw HTML, blocks javascript: links)"]
     [md-ui/markdown-view {:skin sk :markdown/text sample-markdown}]]))

(defn- stat-kpi-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [vstack 12
     [lbl "KPI cards (:up, :down, :flat trends)"]
     [:div {:style {:display "grid" :gap "12px"
                    :gridTemplateColumns
                    "repeat(auto-fit, minmax(180px, 1fr))"}}
      [kpi-ui/stat-kpi {:skin sk :stat/label "Components" :stat/value "73"
                        :stat/trend :up :stat/delta "+9"
                        :stat/hint "vs Wave 6" :stat/icon "C"}]
      [kpi-ui/stat-kpi {:skin sk :stat/label "P95 Latency" :stat/value "11 ms"
                        :stat/trend :down :stat/delta "-3 ms"
                        :stat/hint "faster render" :stat/icon "L"}]
      [kpi-ui/stat-kpi {:skin sk :stat/label "Errors" :stat/value "0"
                        :stat/trend :flat :stat/delta "0%"
                        :stat/hint "all suites green" :stat/icon "E"}]]]))

(defn- svg-bar-chart
  []
  [:svg {:viewBox "0 0 360 140" :role "img"
         :aria-label "Component count growth by wave"
         :style {:width "100%" :maxWidth "420px" :height "140px"}}
   (for [[idx {:keys [wave components]}] (map-indexed vector chart-rows)]
     (let [x (+ 30 (* idx 80))
           h (* components 1.4)
           y (- 115 h)]
       ^{:key wave}
       [:g
        [:rect {:x x :y y :width 48 :height h :rx 6
                :fill "var(--cc-primary, #4f46e5)"}]
        [:text {:x (+ x 24) :y (- y 6) :textAnchor "middle"
                :fontSize 11 :fill "currentColor"} (str components)]
        [:text {:x (+ x 24) :y 132 :textAnchor "middle"
                :fontSize 11 :fill "currentColor"} wave]]))])

(defn- chart-shell-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [vstack 10
     [lbl "Accessible chart-shell (toggle between SVG chart and table)"]
     [kpi-ui/chart-shell
      {:skin sk :chart/title "Catalog Growth"
       :chart/description "Registered components across waves"
       :chart/table-toggle? true
       :chart/columns chart-columns
       :chart/rows chart-rows}
      [svg-bar-chart]]]))

(defn- data-content-parity-card
  [sk]
  (let [s (name sk)]
    [vstack 10
     [lbl (str ":" s)]
     [kpi-ui/stat-kpi {:skin sk :stat/label "Total" :stat/value "73"
                       :stat/trend :up :stat/delta "+14%"}]
     [diff-ui/diff-viewer {:skin sk :diff/title "demo.cljs"
                           :diff/old "a\nb" :diff/new "a\nc"}]
     [md-ui/markdown-view {:skin sk
                           :markdown/text "**Safe** `markdown` link."}]]))

(defn- data-content-parity-view
  [_]
  [:div {:style {:display "grid" :gap "16px"
                 :gridTemplateColumns "repeat(auto-fit, minmax(240px, 1fr))"}}
   (for [sk all-skins]
     ^{:key (name sk)} [data-content-parity-card sk])])

(def VirtualListStory (bridge/reagent->react virtual-list-view))
(def DiffViewerStory (bridge/reagent->react diff-viewer-view))
(def MarkdownViewStory (bridge/reagent->react markdown-view-demo))
(def StatKpiStory (bridge/reagent->react stat-kpi-view))
(def ChartShellStory (bridge/reagent->react chart-shell-view))
(def DataContentSkinParityStory
  (bridge/reagent->react data-content-parity-view))
