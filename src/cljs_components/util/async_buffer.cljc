(ns cljs-components.util.async-buffer
  "Pure .cljc bounded/coalescing buffer for async UI event pipelines."
  (:require [malli.core :as m]))

(def BufferStrategy
  "Overflow strategy when pushing into a full async buffer."
  [:enum :drop-oldest :drop-newest :coalesce-by-key])

(def BufferState
  "Open Malli schema for pure async buffer state."
  [:map {:closed false}
   [:buffer/max-size [:int {:min 1}]]
   [:buffer/strategy BufferStrategy]
   [:buffer/items [:vector :any]]
   [:buffer/dropped [:int {:min 0}]]
   [:buffer/coalesced [:int {:min 0}]]])

(defn init-buffer
  "Creates an empty bounded buffer with :max-size and :strategy."
  ([] (init-buffer {}))
  ([{:keys [max-size strategy key-fn]}]
   {:buffer/max-size (max 1 (long (or max-size 64)))
    :buffer/strategy (if (#{:drop-oldest :drop-newest :coalesce-by-key}
                          strategy)
                       strategy
                       :drop-oldest)
    :buffer/key-fn key-fn
    :buffer/items []
    :buffer/dropped 0
    :buffer/coalesced 0}))

(defn- coalesce-push
  [{:buffer/keys [key-fn items max-size] :as buf} item]
  (let [kfn (or key-fn identity)
        k (kfn item)
        filtered (vec (remove #(= k (kfn %)) items))
        replaced? (< (count filtered) (count items))
        nxt (conj filtered item)
        overflow? (> (count nxt) max-size)
        final-items (if overflow?
                      (subvec nxt (- (count nxt) max-size))
                      nxt)]
    (cond-> (assoc buf :buffer/items final-items)
      replaced? (update :buffer/coalesced (fnil inc 0))
      overflow? (update :buffer/dropped inc))))

(defn push
  "Pushes item into buf according to overflow :buffer/strategy."
  [buf item]
  (let [{:buffer/keys [max-size strategy items]} buf]
    (cond
      (= :coalesce-by-key strategy) (coalesce-push buf item)
      (< (count items) max-size) (update buf :buffer/items conj item)
      (= :drop-newest strategy) (update buf :buffer/dropped inc)
      :else (-> buf
                (assoc :buffer/items (conj (subvec items 1) item))
                (update :buffer/dropped inc)))))

(defn pop-batch
  "Returns {:batch vector :buffer updated-buf} taking up to n oldest items."
  [{:buffer/keys [items] :as buf} n]
  (let [take-n (min (count items) (max 0 (long n)))]
    {:batch (subvec items 0 take-n)
     :buffer (assoc buf :buffer/items (subvec items take-n))}))

(defn drain
  "Removes and returns all queued items as {:batch vec :buffer empty-buf}."
  [{:buffer/keys [items] :as buf}]
  (pop-batch buf (count items)))

(defn peek-all
  "Returns queued items without modifying buf."
  [{:buffer/keys [items]}]
  items)

(defn buffer-count
  "Returns current item count in buf."
  [{:buffer/keys [items]}]
  (count items))

(defn dropped-count
  "Returns cumulative number of overflow-dropped items."
  [{:buffer/keys [dropped]}]
  dropped)

(defn coalesced-count
  "Returns cumulative number of key-coalesced item replacements."
  [{:buffer/keys [coalesced]}]
  (or coalesced 0))

(defn empty-buffer?
  "Returns true when no items are queued."
  [buf]
  (zero? (buffer-count buf)))

(defn valid-buffer?
  "Validates buf against BufferState."
  [buf]
  (m/validate BufferState buf))
