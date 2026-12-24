(ns cljs-components.ui.stat-kpi
  "Thin Reagent adapters for stat-kpi cards and accessible chart-shell."
  (:require [cljs-components.headless.stat-kpi :as sk]
            [cljs-components.style.core :as style]
            [reagent.core :as r]))

(defn stat-kpi
  "Renders a metric KPI card with label, value, delta trend, and hint."
  [{:stat/keys [trend label icon value delta hint] :as props}]
  (let [t (sk/normalize-trend trend)
        slots (style/resolve-slots props :stat-kpi {:trend t})
        s-attr {:data-state (name t)}]
    [:div (style/slot-attrs slots :root s-attr)
     [:div (style/slot-attrs slots :header s-attr)
      [:span (style/slot-attrs slots :label s-attr) label]
      (when icon
        [:span (style/slot-attrs slots :icon nil {:aria-hidden "true"}) icon])]
     [:div (style/slot-attrs slots :value s-attr) value]
     (when (or delta hint)
       [:div (style/slot-attrs slots :footer s-attr)
        (when delta
          [:span (style/slot-attrs slots :delta s-attr)
           (str (sk/trend-symbol t) " " delta)])
        (when hint
          [:span (style/slot-attrs slots :hint s-attr) hint])])]))

(defn- render-table-row
  [slots cols idx row]
  ^{:key idx}
  [:tr
   (for [{ck :col/key} cols]
     ^{:key (str ck)}
     [:td (style/slot-attrs slots :td) (sk/cell-value row ck)])])

(defn- render-fallback-table
  [slots {:chart/keys [columns rows]}]
  (let [cols (sk/normalize-columns columns)]
    [:div (style/slot-attrs slots :table-wrap)
     [:table (style/slot-attrs slots :table)
      [:thead
       [:tr
        (for [{ck :col/key cl :col/label} cols]
          ^{:key (str ck)}
          [:th (style/slot-attrs slots :th nil {:scope "col"}) cl])]]
      [:tbody
       (map-indexed #(render-table-row slots cols %1 %2) (or rows []))]]]))

(defn- render-chart-header
  [slots table-view? view-atom {:chart/keys [title description table-toggle?]}]
  [:div (style/slot-attrs slots :header)
   [:figcaption (style/slot-attrs slots :caption)
    (when title [:div (style/slot-attrs slots :title) title])
    (when description [:div (style/slot-attrs slots :description) description])]
   (when table-toggle?
     [:button (merge (style/slot-attrs slots :toggle-btn)
                     (sk/build-toggle-attrs table-view?)
                     {:on-click #(swap! view-atom not)})
      (if table-view? "View chart" "View table")])])

(defn chart-shell
  "Renders <figure> with <figcaption> and optional chart/table toggle."
  [{:chart/keys [default-view] :as props} & children]
  (r/with-let [table-view? (r/atom (= :table default-view))]
    (let [tv? @table-view?
          slots (style/resolve-slots props :chart-shell {:table-view? tv?})
          s-attr {:data-state (if tv? "table" "chart")}]
      [:figure (style/slot-attrs slots :root s-attr)
       [render-chart-header slots tv? table-view? props]
       (if tv?
         [render-fallback-table slots props]
         (into [:div (style/slot-attrs slots :canvas s-attr)] children))])))
