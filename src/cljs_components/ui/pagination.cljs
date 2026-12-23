(ns cljs-components.ui.pagination
  "Thin Reagent adapter for accessible pagination with ellipsis windowing."
  (:require [cljs-components.headless.pagination :as pg]
            [cljs-components.rf.pagination :as rf-pg]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- render-item
  [slots st idx token on-go-to props]
  (if (= :ellipsis token)
    ^{:key (str "gap-" idx)}
    [:li (style/slot-attrs slots :item)
     [:span (style/slot-attrs slots :ellipsis nil {:aria-hidden "true"}) "…"]]
    (let [active? (= token (:pagination/page st))
          s-attr {:data-state (if active? "active" "inactive")}]
      ^{:key (str "p-" token)}
      [:li (style/slot-attrs slots :item s-attr)
       [:button (merge (style/slot-attrs slots :page-btn s-attr)
                       (pg/build-page-attrs st token props)
                       {:on-click #(on-go-to token)})
        (str token)]])))

(defn- render-step-item
  [slots slot-kw attrs label on-click]
  [:li (style/slot-attrs slots :item)
   [:button (merge (style/slot-attrs slots slot-kw
                                     {:data-state (:data-state attrs)})
                   attrs {:on-click on-click})
    label]])

(defn- render-pagination-body
  [st on-go-to on-prev on-next props]
  (let [slots (style/resolve-slots props :pagination st)
        win {:sibling-count (or (:pagination/sibling-count props) 1)
             :boundary-count (or (:pagination/boundary-count props) 1)}
        tokens (pg/page-items (:pagination/page st)
                              (:pagination/total-pages st) win)
        show-sum? (and (not (false? (:pagination/show-summary? props)))
                       (contains? props :pagination/total-items))]
    [:nav (merge (style/slot-attrs slots :root nil) (pg/build-nav-attrs props))
     (when show-sum?
       [:div (style/slot-attrs slots :summary) (pg/page-range-summary st)])
     [:ul (style/slot-attrs slots :list)
      [render-step-item slots :prev-btn (pg/build-prev-attrs st props)
       (or (:pagination/prev-text props) "Previous") on-prev]
      (doall (map-indexed #(render-item slots st %1 %2 on-go-to props) tokens))
      [render-step-item slots :next-btn (pg/build-next-attrs st props)
       (or (:pagination/next-text props) "Next") on-next]]]))

(defn- pagination-reframe
  [rf-id props]
  (r/with-let [_ (rf/dispatch-sync [::rf-pg/init rf-id props])]
    (rf/dispatch-sync [::rf-pg/reconcile rf-id props])
    (let [st (or @(rf/subscribe [::rf-pg/state rf-id])
                 (pg/init-state props))
          on-go #(rf/dispatch-sync [::rf-pg/go-to rf-id % props])
          on-prev #(rf/dispatch-sync [::rf-pg/prev rf-id props])
          on-next #(rf/dispatch-sync [::rf-pg/next rf-id props])]
      (render-pagination-body st on-go on-prev on-next props))
    (finally (rf/dispatch [::rf-pg/dispose rf-id]))))

(defn- pagination-local
  [props]
  (r/with-let [st-atom (r/atom (pg/init-state props))]
    (let [cur @st-atom
          nxt (pg/reconcile-external cur props)]
      (when-not (identical? cur nxt) (reset! st-atom nxt)))
    (let [notify (fn [nxt]
                   (when-let [f (:on-change props)]
                     (f (:pagination/page nxt))))
          on-go #(notify (swap! st-atom pg/go-to-page %))
          on-prev #(notify (swap! st-atom pg/prev-page))
          on-next #(notify (swap! st-atom pg/next-page))]
      (render-pagination-body @st-atom on-go on-prev on-next props))))

(defn pagination
  "Renders accessible pagination (Controlled or Re-frame via :rf/id)."
  [props]
  (if-let [rf-id (:rf/id props)]
    [pagination-reframe rf-id props]
    [pagination-local props]))
