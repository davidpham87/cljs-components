(ns cljs-components.ui.table
  "Thin Reagent table primitives and accessible sortable data-table."
  (:require [cljs-components.headless.table :as h-tbl]
            [cljs-components.rf.table :as rf-tbl]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- table-slots
  [props]
  (style/resolve-slots (or props {}) :table {}))

(defn- clean-props
  [props]
  (dissoc (or props {}) :skin :slots :slot-mode :class))

(defn table-container
  "Renders a keyboard-scrollable region wrapping a data table."
  [props & children]
  (let [slots (table-slots props)
        base (merge {:tab-index 0 :role "region" :aria-label "Data table"}
                    (clean-props props))]
    (into [:div (style/slot-attrs slots :container nil base)] children)))

(defn table
  "Renders a semantic <table> element."
  [props & children]
  (into [:table (style/slot-attrs (table-slots props) :table nil
                                  (clean-props props))]
        children))

(defn thead
  "Renders a semantic <thead> element."
  [props & children]
  (into [:thead (style/slot-attrs (table-slots props) :thead nil
                                  (clean-props props))]
        children))

(defn tbody
  "Renders a semantic <tbody> element."
  [props & children]
  (into [:tbody (style/slot-attrs (table-slots props) :tbody nil
                                  (clean-props props))]
        children))

(defn tr
  "Renders a semantic <tr> element."
  [props & children]
  (into [:tr (style/slot-attrs (table-slots props) :tr nil
                               (clean-props props))]
        children))

(defn th
  "Renders a semantic <th scope=col> element."
  [props & children]
  (let [base (merge {:scope "col"} (clean-props props))]
    (into [:th (style/slot-attrs (table-slots props) :th nil base)]
          children)))

(defn td
  "Renders a semantic <td> element."
  [props & children]
  (into [:td (style/slot-attrs (table-slots props) :td nil
                               (clean-props props))]
        children))

(defn sortable-header
  "Renders a <th scope=col> with inner sort <button> and aria-sort on <th>."
  [{:col/keys [key label] :keys [sort-state on-sort skin slots]}]
  (let [st-slots (style/resolve-slots {:skin skin :slots slots} :table {})
        a-sort (h-tbl/aria-sort-value sort-state key)
        th-attrs (cond-> {:scope "col"}
                   a-sort (assoc :aria-sort a-sort))
        btn-attrs {:type "button"
                   :aria-description "Sortable"
                   :on-click #(when on-sort (on-sort key))}]
    [:th (style/slot-attrs st-slots :th nil th-attrs)
     [:button (style/slot-attrs st-slots :sort-btn nil btn-attrs)
      label]]))

(defn- header-cell
  [col sort-state on-sort skin slots]
  (let [ck (:col/key col)
        lbl (:col/label col)
        s-slots (style/resolve-slots {:skin skin :slots slots} :table {})]
    (if (:col/sortable? col)
      ^{:key (str ck)}
      [sortable-header {:col/key ck :col/label lbl :sort-state sort-state
                        :on-sort on-sort :skin skin :slots slots}]
      ^{:key (str ck)}
      [:th (style/slot-attrs s-slots :th nil {:scope "col"}) lbl])))

(defn- data-row
  [idx row cols row-key-fn skin slots]
  (let [rk (if row-key-fn (row-key-fn row) idx)
        s-slots (style/resolve-slots {:skin skin :slots slots} :table {})]
    ^{:key (str rk)}
    [:tr (style/slot-attrs s-slots :tr)
     (for [{:col/keys [key render]} cols]
       ^{:key (str key)}
       [:td (style/slot-attrs s-slots :td)
        (if render (render row) (str (get row key "")))])]))

(defn- render-table-region
  [t-slots r-label caption cols sorted sort-state on-sort row-key-fn skin slots]
  [:div (style/slot-attrs t-slots :container nil
                          {:tab-index 0 :role "region" :aria-label r-label})
   [:table (style/slot-attrs t-slots :table)
    (when caption [:caption (style/slot-attrs t-slots :caption) caption])
    [:thead (style/slot-attrs t-slots :thead)
     [:tr (style/slot-attrs t-slots :tr)
      (map #(header-cell % sort-state on-sort skin slots) cols)]]
    [:tbody (style/slot-attrs t-slots :tbody)
     (map-indexed #(data-row %1 %2 cols row-key-fn skin slots) sorted)]]])

(defn- render-data-table
  [sort-state on-sort props]
  (let [{:table/keys [caption columns rows row-key-fn aria-label]
         :keys [skin slots]} props
        cols (vec (or columns []))
        col-map (into {} (map (juxt :col/key identity) cols))
        sorted (h-tbl/sort-rows rows sort-state col-map)
        active-col (some #(when (= (:col/key %) (:sort/key sort-state)) %) cols)
        status-txt (h-tbl/sort-announcement (:col/label active-col)
                                            sort-state (count sorted))
        t-slots (style/resolve-slots {:skin skin :slots slots} :table {})
        r-label (or aria-label caption "Data table")]
    [:div
     (render-table-region t-slots r-label caption cols sorted
                          sort-state on-sort row-key-fn skin slots)
     [:div {:role "status" :aria-live "polite" :class "cc-sr-only"}
      status-txt]]))

(defn- data-table-reframe
  [rf-id props]
  (r/with-let [_ (rf/dispatch-sync [::rf-tbl/init rf-id props])]
    (let [st (or @(rf/subscribe [::rf-tbl/sort-state rf-id])
                 (h-tbl/init-sort props))
          on-s #(do (rf/dispatch-sync [::rf-tbl/toggle-sort rf-id % props])
                    (when-let [f (:on-sort props)] (f %)))]
      (render-data-table st on-s props))
    (finally (rf/dispatch [::rf-tbl/dispose rf-id]))))

(defn data-table
  "Renders a sortable accessible data table (Controlled, local, or :rf/id)."
  [props]
  (cond
    (:rf/id props)
    [data-table-reframe (:rf/id props) props]

    (contains? props :table/sort-state)
    (render-data-table (:table/sort-state props) (:on-sort props) props)

    :else
    (r/with-let [sort-atom (r/atom (h-tbl/init-sort props))]
      (let [on-s #(do (swap! sort-atom h-tbl/toggle-sort %)
                      (when-let [f (:on-sort props)] (f %)))]
        (render-data-table @sort-atom on-s props)))))
