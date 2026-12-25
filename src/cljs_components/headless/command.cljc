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
  [query {:item/keys [id label keywords]} recent-set]
  (let [targets (cons label keywords)
        scores (keep #(:score (fuzzy-score query %)) targets)]
    (when (seq scores)
      (let [best (apply max scores)
            boost (if (and (str/blank? query) (contains? recent-set id))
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
  (let [coll (or items [])
        step (fn [{:keys [seen order] :as acc} {:item/keys [group]}]
               (if (contains? seen group)
                 acc
                 {:seen (conj seen group) :order (conj order group)}))
        {:keys [order]} (reduce step {:seen #{} :order []} coll)
        by-g (group-by :item/group coll)]
    (mapv (fn [g] {:group/label g :group/items (vec (get by-g g))}) order)))

(defn init-state
  "Constructs initial command palette state from open-map props."
  [{:command/keys [id open? default-open? recent-ids]}]
  {:command/id (or id "cc-command")
   :command/open? (boolean (or open? default-open?))
   :command/query ""
   :command/active-id nil
   :command/recent-ids (vec (or recent-ids []))
   :command/last-external open?})

(defn open-palette
  "Opens command palette, clears query, and activates first enabled item."
  [{:command/keys [recent-ids] :as state} items]
  (let [vis (filter-items items "" recent-ids)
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
  [{:command/keys [open?] :as state} items]
  (if open?
    (close-palette state)
    (open-palette state items)))

(defn set-query
  "Updates search query and activates best matching enabled item."
  [{:command/keys [recent-ids] :as state} query items]
  (let [q (str (or query ""))
        vis (filter-items items q recent-ids)
        first-id (roving/first-enabled-id vis roving-opts)]
    (assoc state :command/query q :command/active-id first-id)))

(defn record-recent
  "Prepends item-id to bounded recent history (max 5 unique IDs)."
  [{:command/keys [recent-ids] :as state} item-id]
  (let [prev (remove #(= item-id %) recent-ids)]
    (assoc state :command/recent-ids (vec (take 5 (cons item-id prev))))))

(defn select-item
  "Selects enabled item, records recent history, closes, and emits effect."
  [state {:item/keys [id disabled?] :as item}]
  (if (or (nil? item) disabled?)
    {:state state :effects []}
    {:state (-> state
                (record-recent id)
                (close-palette))
     :effects [[:fx/emit-select id item]]}))

(defn- find-visible-active
  [{:command/keys [active-id]} vis]
  (some (fn [{:item/keys [id] :as item}] (when (= active-id id) item)) vis))

(defn- handle-enter
  [state vis]
  (let [{:item/keys [disabled?] :as hit} (find-visible-active state vis)]
    (if (and hit (not disabled?))
      (assoc (select-item state hit) :prevent-default? true
             :action :select :item hit)
      {:state state :effects [] :prevent-default? false :action :none})))

(defn on-key-down
  "Handles ArrowDown/Up, Home/End, Enter, and Escape inside palette."
  [{:command/keys [query recent-ids active-id] :as state} key-name items]
  (let [vis (filter-items items query recent-ids)]
    (cond
      (#{"ArrowDown" "ArrowUp" "Home" "End"} key-name)
      (let [nxt (roving/move vis active-id key-name roving-opts)]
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
  [{:command/keys [last-external] :as state} ext-open? items]
  (if (= ext-open? last-external)
    state
    (let [s1 (assoc state :command/last-external ext-open?)]
      (if ext-open? (open-palette s1 items) (close-palette s1)))))

(defn build-dialog-attrs
  "Builds native <dialog> attrs for command palette."
  [{:command/keys [id open?]} {:command/keys [aria-label]}]
  {:id id
   :role "dialog"
   :aria-label (or aria-label "Command palette")
   :data-state (if open? "open" "closed")})

(defn build-input-attrs
  "Builds combobox search input attributes for command palette."
  [{:command/keys [id active-id query]} {:command/keys [placeholder]}]
  (cond-> {:id (input-id id)
           :type "text"
           :role "combobox"
           :aria-expanded "true"
           :aria-autocomplete "list"
           :aria-controls (list-id id)
           :autoComplete "off"
           :value query
           :placeholder (or placeholder "Type a command...")}
    active-id (assoc :aria-activedescendant (item-dom-id id active-id))))

(defn build-list-attrs
  "Builds listbox container attributes."
  [{:command/keys [id]}]
  {:id (list-id id)
   :role "listbox"
   :aria-label "Commands"})

(defn build-item-attrs
  "Builds option item attributes."
  [{:command/keys [id active-id]} {iid :item/id :item/keys [disabled?]}]
  (let [dis? (boolean disabled?)
        active? (and (not dis?) (= iid active-id))]
    (cond-> {:id (item-dom-id id iid)
             :role "option"
             :aria-selected (boolean active?)
             :data-state (cond dis? "disabled" active? "active" :else "idle")}
      dis? (assoc :aria-disabled "true"))))

(defn valid-state?
  "Validates a state map against CommandState."
  [state]
  (m/validate CommandState state))
