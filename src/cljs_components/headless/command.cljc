(ns cljs-components.headless.command
  "Pure .cljc command palette fuzzy matching, grouping, and ARIA builders."
  (:require [cljs-components.headless.roving :as roving]
            [clojure.string :as str]
            [malli.core :as m]))

(def CommandItem
  "Open Malli schema for a command palette action item."
  [:map {:closed false}
   [:item/id :any]
   [:item/label :string]
   [:item/group {:optional true} [:maybe :string]]
   [:item/keywords {:optional true} [:vector :string]]
   [:item/shortcut {:optional true} :string]
   [:item/disabled? {:optional true} :boolean]])

(def CommandState
  "Open Malli schema for isolated command palette state."
  [:map {:closed false}
   [:command/id :string]
   [:command/open? :boolean]
   [:command/query :string]
   [:command/active-id :any]
   [:command/recent-ids [:vector :any]]
   [:command/last-external :any]])

(def ^:private roving-opts
  {:id-key :item/id
   :disabled-key :item/disabled?
   :orientation :vertical
   :wrap? true})

(defn list-id
  "Deterministic DOM id for the command palette listbox."
  [id]
  (str id "-list"))

(defn input-id
  "Deterministic DOM id for the command palette search input."
  [id]
  (str id "-input"))

(defn item-dom-id
  "Deterministic DOM id for an item inside the command palette."
  [cmd-id item-id]
  (let [s (if (keyword? item-id)
            (str (when-let [n (namespace item-id)] (str n "-"))
                 (name item-id))
            (str item-id))]
    (str cmd-id "-item-" s)))

(defn- boundary-char?
  [target idx]
  (or (zero? idx)
      (contains? #{\space \- \_ \/} (nth target (dec idx)))))

(defn- subseq-score
  [needle target]
  (let [n (count needle)
        t (count target)]
    (loop [ni 0 ti 0 prev -2 score 0]
      (cond
        (= ni n) {:match? true :score score}
        (= ti t) nil
        (= (nth needle ni) (nth target ti))
        (let [bonus (cond
                      (= ti (inc prev)) 15
                      (boundary-char? target ti) 12
                      :else 5)
              gap (if (and (>= prev 0) (> ti (inc prev))) -1 0)]
          (recur (inc ni) (inc ti) ti (+ score bonus gap)))
        :else (recur ni (inc ti) prev score)))))

(defn fuzzy-score
  "Scores how well query matches target string; returns nil on no match."
  [query target]
  (let [q (str/lower-case (str/trim (str (or query ""))))
        t (str/lower-case (str (or target "")))]
    (cond
      (str/blank? q) {:match? true :score 0}
      (= q t) {:match? true :score 1000}
      (str/starts-with? t q)
      {:match? true :score (+ 500 (max 0 (- 50 (count t))))}
      (str/includes? t q)
      {:match? true :score (+ 250 (max 0 (- 50 (str/index-of t q))))}
      :else (subseq-score q t))))

(defn- item-score
  [query item recent-set]
  (let [targets (cons (:item/label item) (:item/keywords item))
        scores (keep #(:score (fuzzy-score query %)) targets)]
    (when (seq scores)
      (let [best (apply max scores)
            boost (if (and (str/blank? query)
                           (contains? recent-set (:item/id item)))
                    20 0)]
        (+ best boost)))))

(defn filter-items
  "Filters and ranks items by fuzzy score; boosts recent items on blank query."
  ([items query]
   (filter-items items query []))
  ([items query recent-ids]
   (let [q (str/trim (str (or query "")))
         rset (set (or recent-ids []))]
     (->> (or items [])
          (keep (fn [item]
                  (when-let [sc (item-score q item rset)]
                    {:item item :score sc})))
          (sort-by #(- (:score %)))
          (mapv :item)))))

(defn group-items
  "Groups items preserving first-seen group order."
  [items]
  (let [order (reduce (fn [acc item]
                        (let [g (:item/group item)]
                          (if (some #(= % g) acc) acc (conj acc g))))
                      []
                      (or items []))
        by-g (group-by :item/group (or items []))]
    (mapv (fn [g] {:group/label g :group/items (vec (get by-g g))}) order)))

(defn init-state
  "Constructs initial command palette state from open-map props."
  [props]
  {:command/id (or (:command/id props) "cc-command")
   :command/open? (boolean (or (:command/open? props)
                               (:command/default-open? props)))
   :command/query ""
   :command/active-id nil
   :command/recent-ids (vec (or (:command/recent-ids props) []))
   :command/last-external (:command/open? props)})

(defn open-palette
  "Opens command palette, clears query, and activates first enabled item."
  [state items]
  (let [vis (filter-items items "" (:command/recent-ids state))
        first-id (roving/first-enabled-id vis roving-opts)]
    (assoc state
           :command/open? true
           :command/query ""
           :command/active-id first-id)))

(defn close-palette
  "Closes command palette and clears query and active item."
  [state]
  (assoc state
         :command/open? false
         :command/query ""
         :command/active-id nil))

(defn toggle-palette
  "Toggles command palette open/closed state."
  [state items]
  (if (:command/open? state)
    (close-palette state)
    (open-palette state items)))

(defn set-query
  "Updates search query and activates best matching enabled item."
  [state query items]
  (let [q (str (or query ""))
        vis (filter-items items q (:command/recent-ids state))
        first-id (roving/first-enabled-id vis roving-opts)]
    (assoc state :command/query q :command/active-id first-id)))

(defn record-recent
  "Prepends item-id to bounded recent history (max 5 unique IDs)."
  [state item-id]
  (let [prev (remove #(= item-id %) (:command/recent-ids state))]
    (assoc state :command/recent-ids (vec (take 5 (cons item-id prev))))))

(defn select-item
  "Selects enabled item, records recent history, closes, and emits effect."
  [state item]
  (if (or (nil? item) (:item/disabled? item))
    {:state state :effects []}
    {:state (-> state
                (record-recent (:item/id item))
                (close-palette))
     :effects [[:fx/emit-select (:item/id item) item]]}))

(defn- find-visible-active
  [state vis]
  (let [aid (:command/active-id state)]
    (some #(when (= aid (:item/id %)) %) vis)))

(defn- handle-enter
  [state vis]
  (let [hit (find-visible-active state vis)]
    (if (and hit (not (:item/disabled? hit)))
      (assoc (select-item state hit) :prevent-default? true
             :action :select :item hit)
      {:state state :effects [] :prevent-default? false :action :none})))

(defn on-key-down
  "Handles ArrowDown/Up, Home/End, Enter, and Escape inside palette."
  [state key-name items]
  (let [vis (filter-items items (:command/query state)
                          (:command/recent-ids state))]
    (cond
      (#{"ArrowDown" "ArrowUp" "Home" "End"} key-name)
      (let [nxt (roving/move vis (:command/active-id state)
                             key-name roving-opts)]
        {:state (assoc state :command/active-id nxt)
         :focus-id nxt :prevent-default? true :action :move})
      (= "Enter" key-name) (handle-enter state vis)
      (= "Escape" key-name)
      {:state (close-palette state) :effects []
       :prevent-default? true :action :close}
      :else
      {:state state :effects [] :prevent-default? false :action :none})))

(defn reconcile-external
  "Syncs controlled external :command/open? when it changes."
  [state ext-open? items]
  (if (= ext-open? (:command/last-external state))
    state
    (let [s1 (assoc state :command/last-external ext-open?)]
      (if ext-open? (open-palette s1 items) (close-palette s1)))))

(defn build-dialog-attrs
  "Builds native <dialog> attrs for command palette."
  [state props]
  {:id (:command/id state)
   :role "dialog"
   :aria-label (or (:command/aria-label props) "Command palette")
   :data-state (if (:command/open? state) "open" "closed")})

(defn build-input-attrs
  "Builds combobox search input attributes for command palette."
  [state props]
  (let [id (:command/id state)
        aid (:command/active-id state)]
    (cond-> {:id (input-id id)
             :type "text"
             :role "combobox"
             :aria-expanded "true"
             :aria-autocomplete "list"
             :aria-controls (list-id id)
             :autoComplete "off"
             :value (:command/query state)
             :placeholder (or (:command/placeholder props)
                              "Type a command...")}
      aid (assoc :aria-activedescendant (item-dom-id id aid)))))

(defn build-list-attrs
  "Builds listbox container attributes."
  [state]
  {:id (list-id (:command/id state))
   :role "listbox"
   :aria-label "Commands"})

(defn build-item-attrs
  "Builds option item attributes."
  [state item]
  (let [iid (:item/id item)
        dis? (boolean (:item/disabled? item))
        active? (and (not dis?) (= iid (:command/active-id state)))]
    (cond-> {:id (item-dom-id (:command/id state) iid)
             :role "option"
             :aria-selected (boolean active?)
             :data-state (cond dis? "disabled" active? "active" :else "idle")}
      dis? (assoc :aria-disabled "true"))))

(defn valid-state?
  "Validates a state map against CommandState."
  [state]
  (m/validate CommandState state))
