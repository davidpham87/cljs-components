(ns cljs-components.headless.roving
  "Pure .cljc roving tabindex navigation engine for lists, tabs, and menus.")

(defn- item-disabled?
  [item {:keys [disabled-key disabled-fn]
         :or {disabled-key :disabled?}}]
  (boolean (if disabled-fn
             (disabled-fn item)
             (get item disabled-key))))

(defn enabled-ids
  "Returns vector of enabled item IDs in declaration order."
  ([items]
   (enabled-ids items {}))
  ([items {:keys [id-key] :or {id-key :id} :as opts}]
   (->> (or items [])
        (remove #(item-disabled? % opts))
        (mapv #(get % id-key)))))

(defn first-enabled-id
  "Returns the first enabled item ID, or nil if none are enabled."
  ([items]
   (first-enabled-id items {}))
  ([items opts]
   (first (enabled-ids items opts))))

(defn last-enabled-id
  "Returns the last enabled item ID, or nil if none are enabled."
  ([items]
   (last-enabled-id items {}))
  ([items opts]
   (peek (enabled-ids items opts))))

(defn- index-of-id
  [ids target]
  (first (keep-indexed #(when (= %2 target) %1) ids)))

(defn- first-enabled-in
  [slice {:keys [id-key] :or {id-key :id} :as opts}]
  (some #(when-not (item-disabled? % opts) (get % id-key)) slice))

(defn- adjacent-enabled-id
  [items-vec raw-idx delta wrap? ids opts]
  (let [after (subvec items-vec (inc raw-idx))
        before (rseq (subvec items-vec 0 raw-idx))]
    (if (neg? delta)
      (or (first-enabled-in before opts)
          (if wrap? (peek ids) (first ids)))
      (or (first-enabled-in after opts)
          (if wrap? (first ids) (peek ids))))))

(defn- raw-index-of-id
  [items-vec target {:keys [id-key] :or {id-key :id}}]
  (first (keep-indexed #(when (= (get %2 id-key) target) %1) items-vec)))

(defn step-enabled-id
  "Steps delta (+1/-1) from current-id across enabled items."
  ([items current-id delta]
   (step-enabled-id items current-id delta {}))
  ([items current-id delta {:keys [wrap?] :or {wrap? true} :as opts}]
   (let [items-vec (vec (or items []))
         ids (enabled-ids items-vec opts)
         n (count ids)]
     (when (pos? n)
       (if-let [idx (index-of-id ids current-id)]
         (let [raw (+ idx delta)
               target (if wrap? (mod raw n) (max 0 (min (dec n) raw)))]
           (nth ids target))
         (if-let [raw-idx (raw-index-of-id items-vec current-id opts)]
           (adjacent-enabled-id items-vec raw-idx delta wrap? ids opts)
           (if (neg? delta) (peek ids) (first ids))))))))

(defn next-enabled-id
  "Returns the next enabled item ID after current-id."
  ([items current-id]
   (next-enabled-id items current-id {}))
  ([items current-id opts]
   (step-enabled-id items current-id 1 opts)))

(defn prev-enabled-id
  "Returns the previous enabled item ID before current-id."
  ([items current-id]
   (prev-enabled-id items current-id {}))
  ([items current-id opts]
   (step-enabled-id items current-id -1 opts)))

(def ^:private intent-maps
  {:horizontal {"ArrowRight" :next "ArrowLeft" :prev
                "Home" :first "End" :last}
   :vertical {"ArrowDown" :next "ArrowUp" :prev
              "Home" :first "End" :last}
   :both {"ArrowRight" :next "ArrowDown" :next
          "ArrowLeft" :prev "ArrowUp" :prev
          "Home" :first "End" :last}})

(def ^:private rtl-intent-maps
  {:horizontal {"ArrowLeft" :next "ArrowRight" :prev
                "Home" :first "End" :last}
   :vertical {"ArrowDown" :next "ArrowUp" :prev
              "Home" :first "End" :last}
   :both {"ArrowLeft" :next "ArrowDown" :next
          "ArrowRight" :prev "ArrowUp" :prev
          "Home" :first "End" :last}})

(defn key->intent
  "Maps a keyboard key name to :next, :prev, :first, :last, or nil."
  ([key-name]
   (key->intent key-name {}))
  ([key-name {:keys [orientation dir]
              :or {orientation :horizontal dir :ltr}}]
   (let [maps (if (= :rtl dir) rtl-intent-maps intent-maps)]
     (get-in maps [(or orientation :horizontal) key-name]))))

(defn move
  "Applies a keyboard key transition and returns target enabled ID or nil."
  ([items current-id key-name]
   (move items current-id key-name {}))
  ([items current-id key-name opts]
   (when-let [intent (key->intent key-name opts)]
     (case intent
       :first (first-enabled-id items opts)
       :last (last-enabled-id items opts)
       :next (next-enabled-id items current-id opts)
       :prev (prev-enabled-id items current-id opts)
       nil))))
