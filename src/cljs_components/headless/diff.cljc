(ns cljs-components.headless.diff
  "Pure .cljc bounded LCS line diff, summary, and split-row builder."
  (:require [clojure.string :as str]
            [malli.core :as m]))

(def ^:private max-dp-cells 250000)

(def DiffEntry
  "Open Malli schema for a single line-diff entry."
  [:map {:closed false}
   [:diff/type [:enum :same :add :remove]]
   [:diff/old-line [:maybe :int]]
   [:diff/new-line [:maybe :int]]
   [:diff/text :string]])

(defn split-lines
  "Splits text into lines; empty string returns empty vector."
  [s]
  (let [txt (str (or s ""))]
    (if (= "" txt) [] (str/split txt #"\r?\n" -1))))

(defn- common-prefix-len
  [a b]
  (let [lim (min (count a) (count b))]
    (loop [i 0]
      (if (and (< i lim) (= (nth a i) (nth b i)))
        (recur (inc i))
        i))))

(defn- common-suffix-len
  [a b prefix]
  (let [lim (min (- (count a) prefix) (- (count b) prefix))
        na (count a)
        nb (count b)]
    (loop [k 0]
      (if (and (< k lim) (= (nth a (- na 1 k)) (nth b (- nb 1 k))))
        (recur (inc k))
        k))))

(defn- lcs-table
  [a b]
  (let [m (count a)
        n (count b)
        init-row (vec (repeat (inc n) 0))]
    (reduce
     (fn [dp i]
       (let [ai (nth a (dec i))
             prev-row (nth dp (dec i))
             row (reduce
                  (fn [r j]
                    (let [v (if (= ai (nth b (dec j)))
                              (inc (nth prev-row (dec j)))
                              (max (nth prev-row j) (nth r (dec j))))]
                      (conj r v)))
                  [0]
                  (range 1 (inc n)))]
         (conj dp row)))
     [init-row]
     (range 1 (inc m)))))

(defn- entry
  [t old-l new-l txt]
  {:diff/type t :diff/old-line old-l :diff/new-line new-l :diff/text txt})

(defn- backtrack-lcs
  [a b dp old-base new-base]
  (loop [i (count a) j (count b) acc '()]
    (cond
      (and (zero? i) (zero? j)) (vec acc)
      (and (pos? i) (pos? j) (= (nth a (dec i)) (nth b (dec j))))
      (recur (dec i) (dec j)
             (conj acc (entry :same (+ old-base i) (+ new-base j)
                              (nth a (dec i)))))
      (and (pos? j) (or (zero? i)
                        (>= (nth (nth dp i) (dec j))
                            (nth (nth dp (dec i)) j))))
      (recur i (dec j)
             (conj acc (entry :add nil (+ new-base j) (nth b (dec j)))))
      :else
      (recur (dec i) j
             (conj acc (entry :remove (+ old-base i) nil (nth a (dec i))))))))

(defn- fallback-diff
  [a b old-base new-base]
  (let [rems (map-indexed (fn [i t] {:diff/type :remove
                                     :diff/old-line (+ old-base i 1)
                                     :diff/new-line nil :diff/text t}) a)
        adds (map-indexed (fn [j t] {:diff/type :add :diff/old-line nil
                                     :diff/new-line (+ new-base j 1)
                                     :diff/text t}) b)]
    (vec (concat rems adds))))

(defn- same-entries
  [lines old-base new-base]
  (vec (map-indexed (fn [i t] {:diff/type :same
                               :diff/old-line (+ old-base i 1)
                               :diff/new-line (+ new-base i 1)
                               :diff/text t}) lines)))

(defn compute-diff
  "Computes lossless line diff between old-text and new-text."
  [old-text new-text]
  (let [a (split-lines old-text)
        b (split-lines new-text)
        pre (common-prefix-len a b)
        suf (common-suffix-len a b pre)
        mid-a (subvec a pre (- (count a) suf))
        mid-b (subvec b pre (- (count b) suf))
        mid (if (<= (* (count mid-a) (count mid-b)) max-dp-cells)
              (backtrack-lcs mid-a mid-b (lcs-table mid-a mid-b) pre pre)
              (fallback-diff mid-a mid-b pre pre))
        suf-lines (subvec a (- (count a) suf))]
    (vec (concat (same-entries (subvec a 0 pre) 0 0)
                 mid
                 (same-entries suf-lines (- (count a) suf)
                               (- (count b) suf))))))

(defn summarize-diff
  "Counts :added, :removed, and :unchanged lines in diff entries."
  [entries]
  (reduce (fn [acc {:diff/keys [type]}]
            (case type
              :add (update acc :added inc)
              :remove (update acc :removed inc)
              :same (update acc :unchanged inc)
              acc))
          {:added 0 :removed 0 :unchanged 0}
          entries))

(defn- pair-changes
  [rems adds]
  (let [lim (max (count rems) (count adds))]
    (mapv (fn [k]
            {:left (get rems k)
             :right (get adds k)})
          (range lim))))

(defn split-rows
  "Pairs consecutive :remove/:add runs into side-by-side {:left :right} rows."
  [entries]
  (loop [rem entries rems [] adds [] out []]
    (if (empty? rem)
      (into out (pair-changes rems adds))
      (let [{:diff/keys [type] :as e} (first rem)
            rest-e (rest rem)]
        (case type
          :same (recur rest-e [] []
                       (conj (into out (pair-changes rems adds))
                             {:left e :right e}))
          :remove (recur rest-e (conj rems e) adds out)
          :add (recur rest-e rems (conj adds e) out))))))

(defn valid-entry?
  "Validates a diff entry against DiffEntry."
  [e]
  (m/validate DiffEntry e))
