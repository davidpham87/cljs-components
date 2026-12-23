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

(defn- prim-attrs
  [props slot-kw extra]
  (let [slots (table-slots props)
        base (merge extra (clean-props props))
        cls (style/join-classes (get slots slot-kw "") (:class props))]
    (cond-> (merge {:data-slot (name slot-kw)} base)
      (seq cls) (assoc :class cls))))

(defn table-container
  "Renders a keyboard-scrollable region wrapping a data table."
  [props & children]
  (into [:div (prim-attrs props :container
                          {:tab-index 0 :role "region"
                           :aria-label "Data table"})]
        children))

(defn table
  "Renders a semantic <table> element."
  [props & children]
  (into [:table (prim-attrs props :table nil)] children))

(defn thead
  "Renders a semantic <thead> element."
  [props & children]
  (into [:thead (prim-attrs props :thead nil)] children))

(defn tbody
  "Renders a semantic <tbody> element."
  [props & children]
  (into [:tbody (prim-attrs props :tbody nil)] children))

(defn tr
  "Renders a semantic <tr> element."
  [props & children]
  (into [:tr (prim-attrs props :tr nil)] children))

(defn th
  "Renders a semantic <th scope=col> element."
  [props & children]
  (into [:th (prim-attrs props :th {:scope "col"})] children))

(defn td
  "Renders a semantic <td> element."
  [props & children]
  (into [:td (prim-attrs props :td nil)] children))

(defn- sort-arrow
  [a-sort]
  (case a-sort
    "ascending" "▲"
    "descending" "▼"
    ""))

(defn sortable-header
  "Renders a <th scope=col> with inner sort <button> and aria-sort on <th>."
  [{:col/keys [key label]
    :keys [sort-state on-sort skin slots slot-mode resolved-slots]}]
  (let [st-slots (or resolved-slots
                     (style/resolve-slots
                      {:skin skin :slots slots :slot-mode slot-mode} :table {}))
        a-sort (h-tbl/aria-sort-value sort-state key)
        th-attrs (cond-> {:scope "col"} a-sort (assoc :aria-sort a-sort))
        btn-attrs {:type "button" :aria-description "Sortable"
                   :on-click #(when on-sort (on-sort key))}]
    [:th (style/slot-attrs st-slots :th nil th-attrs)
     [:button (style/slot-attrs st-slots :sort-btn nil btn-attrs)
      [:span label]
      [:span (style/slot-attrs st-slots :sort-icon {:aria-hidden "true"})
       (sort-arrow a-sort)]]]))

(defn- header-cell
  [col sort-state on-sort t-slots]
  (let [ck (:col/key col)
        lbl (:col/label col)]
    (if (:col/sortable? col)
      ^{:key (str ck)}
      [sortable-header {:col/key ck :col/label lbl :sort-state sort-state
                        :on-sort on-sort :resolved-slots t-slots}]
      ^{:key (str ck)}
      [:th (style/slot-attrs t-slots :th nil {:scope "col"}) lbl])))

(defn- row-attrs
  [t-slots row on-row-click]
  (if on-row-click
    (style/slot-attrs t-slots :tr {:data-clickable "true"}
                      {:tab-index 0
                       :on-click #(on-row-click row %)
                       :on-key-down (fn [^js e]
                                      (when (#{"Enter" " "} (.-key e))
                                        (.preventDefault e)
                                        (on-row-click row e)))})
    (style/slot-attrs t-slots :tr)))

(defn- data-row
  [idx row cols row-key-fn t-slots on-row-click]
  (let [rk (if row-key-fn (row-key-fn row) idx)]
    ^{:key (str rk)}
    [:tr (row-attrs t-slots row on-row-click)
     (for [{:col/keys [key render]} cols]
       ^{:key (str key)}
       [:td (style/slot-attrs t-slots :td)
        (if render (render row) (str (get row key "")))])]))

(defn- empty-row
  [t-slots col-count empty-node]
  [:tr (style/slot-attrs t-slots :tr)
   [:td (style/slot-attrs t-slots :empty nil {:col-span (max 1 col-count)})
    empty-node]])

(defn- render-table-region
  [t-slots r-label caption cols sorted sort-state on-sort row-key-fn
   empty-node on-row-click]
  [:div (style/slot-attrs t-slots :container nil
                          {:tab-index 0 :role "region" :aria-label r-label})
   [:table (style/slot-attrs t-slots :table)
    (when caption [:caption (style/slot-attrs t-slots :caption) caption])
    [:thead (style/slot-attrs t-slots :thead)
     [:tr (style/slot-attrs t-slots :tr)
      (map #(header-cell % sort-state on-sort t-slots) cols)]]
    [:tbody (style/slot-attrs t-slots :tbody)
     (if (and (empty? sorted) (some? empty-node))
       (empty-row t-slots (count cols) empty-node)
       (map-indexed #(data-row %1 %2 cols row-key-fn t-slots on-row-click)
                    sorted))]]])

(defn- render-data-table
  [sort-state on-sort props]
  (let [{:table/keys [caption columns rows row-key-fn aria-label empty]
         :keys [on-row-click]} props
        cols (vec (or columns []))
        col-map (into {} (map (juxt :col/key identity) cols))
        sorted (h-tbl/sort-rows rows sort-state col-map)
        active-col (some #(when (= (:col/key %) (:sort/key sort-state)) %) cols)
        status-txt (h-tbl/sort-announcement (:col/label active-col)
                                            sort-state (count sorted))
        t-slots (style/resolve-slots props :table {})
        r-label (or aria-label caption "Data table")]
    [:div (style/slot-attrs t-slots :root {:data-state "idle"})
     (render-table-region t-slots r-label caption cols sorted sort-state
                          on-sort row-key-fn empty on-row-click)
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
