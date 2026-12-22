(ns cljs-components.headless.table
  "Pure .cljc sorting state machine and ARIA helpers for accessible tables."
  (:require [clojure.string :as str]
            [malli.core :as m]))

(def SortDir
  "Supported column sort directions."
  [:enum :asc :desc])

(def SortState
  "Open Malli schema for table sort state."
  [:map {:closed false}
   [:sort/key {:optional true} [:maybe :any]]
   [:sort/dir SortDir]])

(defn init-sort
  "Constructs initial sort state map from props."
  [props]
  {:sort/key (:sort/key props)
   :sort/dir (or (:sort/dir props) :asc)})

(defn toggle-sort
  "Toggles :asc/:desc on same column; switches to :asc on a new column."
  [sort-state col-key]
  (if (= col-key (:sort/key sort-state))
    {:sort/key col-key
     :sort/dir (if (= :asc (:sort/dir sort-state)) :desc :asc)}
    {:sort/key col-key
     :sort/dir :asc}))

(defn aria-sort-value
  "Returns ascending/descending ONLY for active sorted column; else nil."
  [sort-state col-key]
  (when (= col-key (:sort/key sort-state))
    (if (= :desc (:sort/dir sort-state))
      "descending"
      "ascending")))

(defn- compare-non-nil
  [a b]
  (cond
    (and (number? a) (number? b)) (compare a b)
    (and (string? a) (string? b))
    (compare (str/lower-case a) (str/lower-case b))
    (and (keyword? a) (keyword? b)) (compare (name a) (name b))
    :else (compare (str/lower-case (str a)) (str/lower-case (str b)))))

(defn- compare-values
  [dir a b]
  (cond
    (and (nil? a) (nil? b)) 0
    (nil? a) 1
    (nil? b) -1
    :else (let [c (compare-non-nil a b)]
            (if (= dir :desc) (- c) c))))

(defn sort-rows
  "Returns stably sorted vector of rows based on sort-state and col-spec map."
  [rows sort-state col-spec-map]
  (let [row-vec (vec (or rows []))
        k (:sort/key sort-state)
        dir (or (:sort/dir sort-state) :asc)]
    (if (nil? k)
      row-vec
      (let [spec (get col-spec-map k)
            key-fn (or (:col/key-fn spec) #(get % k))]
        (vec (sort-by key-fn #(compare-values dir %1 %2) row-vec))))))

(defn sort-announcement
  "Formats live status text announcing current sort order and row count."
  [col-label sort-state row-count]
  (if (nil? (:sort/key sort-state))
    ""
    (let [dir-txt (if (= :desc (:sort/dir sort-state))
                    "descending"
                    "ascending")]
      (str "Sorted by " col-label ", " dir-txt ", " row-count " rows"))))

(defn valid-sort-state?
  "Validates sort-state against SortState."
  [sort-state]
  (m/validate SortState sort-state))
