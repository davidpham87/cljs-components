(ns cljs-components.ui.stat-kpi
  "Thin Reagent adapters for stat-kpi cards and accessible chart-shell."
  (:require [cljs-components.headless.stat-kpi :as sk]
            [cljs-components.style.core :as style]
            [reagent.core :as r]))

(defn stat-kpi
  "Renders a metric KPI card with label, value, delta trend, and hint."
  [props]
  (let [trend (sk/normalize-trend (:stat/trend props))
        slots (style/resolve-slots props :stat-kpi {:trend trend})
        s-attr {:data-state (name trend)}]
    [:div (style/slot-attrs slots :root s-attr)
     [:div (style/slot-attrs slots :header s-attr)
      [:span (style/slot-attrs slots :label s-attr) (:stat/label props)]
      (when-let [icon (:stat/icon props)]
        [:span (style/slot-attrs slots :icon nil {:aria-hidden "true"}) icon])]
     [:div (style/slot-attrs slots :value s-attr) (:stat/value props)]
     (when (or (:stat/delta props) (:stat/hint props))
       [:div (style/slot-attrs slots :footer s-attr)
        (when-let [delta (:stat/delta props)]
          [:span (style/slot-attrs slots :delta s-attr)
           (str (sk/trend-symbol trend) " " delta)])
        (when-let [hint (:stat/hint props)]
          [:span (style/slot-attrs slots :hint s-attr) hint])])]))

(defn- render-table-row
  [slots cols idx row]
  ^{:key idx}
  [:tr
   (for [c cols]
     ^{:key (str (:col/key c))}
     [:td (style/slot-attrs slots :td) (sk/cell-value row (:col/key c))])])

(defn- render-fallback-table
  [slots props]
  (let [cols (sk/normalize-columns (:chart/columns props))
        rows (or (:chart/rows props) [])]
    [:div (style/slot-attrs slots :table-wrap)
     [:table (style/slot-attrs slots :table)
      [:thead
       [:tr
        (for [c cols]
          ^{:key (str (:col/key c))}
          [:th (style/slot-attrs slots :th nil {:scope "col"})
           (:col/label c)])]]
      [:tbody
       (map-indexed #(render-table-row slots cols %1 %2) rows)]]]))

(defn- render-chart-header
  [slots table-view? view-atom props]
  [:div (style/slot-attrs slots :header)
   [:figcaption (style/slot-attrs slots :caption)
    (when-let [title (:chart/title props)]
      [:div (style/slot-attrs slots :title) title])
    (when-let [desc (:chart/description props)]
      [:div (style/slot-attrs slots :description) desc])]
   (when (:chart/table-toggle? props)
     [:button (merge (style/slot-attrs slots :toggle-btn)
                     (sk/build-toggle-attrs table-view?)
                     {:on-click #(swap! view-atom not)})
      (if table-view? "View chart" "View table")])])

(defn chart-shell
  "Renders <figure> with <figcaption> and optional chart/table toggle."
  [props & children]
  (r/with-let [table-view? (r/atom (= :table (:chart/default-view props)))]
    (let [tv? @table-view?
          slots (style/resolve-slots props :chart-shell {:table-view? tv?})
          s-attr {:data-state (if tv? "table" "chart")}]
      [:figure (style/slot-attrs slots :root s-attr)
       [render-chart-header slots tv? table-view? props]
       (if tv?
         [render-fallback-table slots props]
         (into [:div (style/slot-attrs slots :canvas s-attr)] children))])))
