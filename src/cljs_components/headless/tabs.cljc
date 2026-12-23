(ns cljs-components.headless.tabs
  "Pure .cljc WAI-ARIA tabs state machine, roving focus, and key intents."
  (:require [cljs-components.headless.roving :as roving]
            [malli.core :as m]))

(def ^:private roving-keys
  {:id-key :tab/id :disabled-key :tab/disabled?})

(def TabItem
  "Open Malli schema for a tab definition map."
  [:map {:closed false}
   [:tab/id :any]
   [:tab/label :string]
   [:tab/disabled? {:optional true} :boolean]])

(def TabsState
  "Open Malli schema for isolated tabs instance state."
  [:map {:closed false}
   [:tabs/id :string]
   [:tabs/active-id :any]
   [:tabs/focused-id :any]
   [:tabs/activation [:enum :auto :manual]]
   [:tabs/last-external :any]])

(defn- key-str
  [tab-id]
  (if (keyword? tab-id)
    (if-let [ns-part (namespace tab-id)]
      (str ns-part "-" (name tab-id))
      (name tab-id))
    (str tab-id)))

(defn tab-dom-id
  "Deterministic DOM id for a tab button."
  [group-id tab-id]
  (str group-id "-tab-" (key-str tab-id)))

(defn panel-dom-id
  "Deterministic DOM id for a tab panel."
  [group-id tab-id]
  (str group-id "-panel-" (key-str tab-id)))

(defn enabled-ids
  "Returns vector of non-disabled tab IDs in declaration order."
  [items]
  (roving/enabled-ids items roving-keys))

(defn init-state
  "Constructs initial tabs state, choosing first enabled tab if omitted."
  [props]
  (let [ids (enabled-ids (:tabs/items props))
        valid-ids (set ids)
        raw-active (or (:tabs/active-id props)
                       (:tabs/default-active-id props))
        active (if (contains? valid-ids raw-active) raw-active (first ids))
        act-mode (if (= :manual (:tabs/activation props)) :manual :auto)]
    {:tabs/id (or (:tabs/id props) "cc-tabs")
     :tabs/active-id active
     :tabs/focused-id active
     :tabs/activation act-mode
     :tabs/last-external (:tabs/active-id props)}))

(defn select-tab
  "Selects and focuses tab-id if it is enabled."
  [state items tab-id]
  (if (some #{tab-id} (enabled-ids items))
    (assoc state
           :tabs/active-id tab-id
           :tabs/focused-id tab-id)
    state))

(defn reconcile-external
  "Syncs controlled external :tabs/active-id when it changes."
  [state items ext-id]
  (if (= ext-id (:tabs/last-external state))
    state
    (let [s1 (assoc state :tabs/last-external ext-id)]
      (if (some #{ext-id} (enabled-ids items))
        (assoc s1 :tabs/active-id ext-id :tabs/focused-id ext-id)
        s1))))

(defn next-enabled-id
  "Computes next enabled tab id with wrap-around for :next/:prev/:first/:last."
  [items current-id dir]
  (case dir
    :first (roving/first-enabled-id items roving-keys)
    :last (roving/last-enabled-id items roving-keys)
    :next (roving/next-enabled-id items current-id roving-keys)
    :prev (roving/prev-enabled-id items current-id roving-keys)
    current-id))

(defn- key->dir
  [key-name orientation]
  (roving/key->intent key-name {:orientation (or orientation :horizontal)}))

(defn- move-focus
  [state items cur dir]
  (let [nxt (next-enabled-id items cur dir)
        s1 (assoc state :tabs/focused-id nxt)
        s2 (if (= :auto (:tabs/activation state))
             (assoc s1 :tabs/active-id nxt)
             s1)]
    {:state s2 :focus-id nxt :prevent-default? true}))

(defn on-key-down
  "Pure keyboard transition returning {:state :focus-id :prevent-default?}."
  [state items key-name orientation]
  (let [cur (or (:tabs/focused-id state) (:tabs/active-id state))
        dir (key->dir key-name orientation)]
    (cond
      dir (move-focus state items cur dir)
      (and (= :manual (:tabs/activation state)) (#{"Enter" " "} key-name))
      {:state (select-tab state items cur) :focus-id cur :prevent-default? true}
      :else {:state state :focus-id nil :prevent-default? false})))

(defn build-tablist-attrs
  "Builds ARIA tablist container attributes."
  [state props]
  (let [orient (if (= :vertical (:tabs/orientation props))
                 "vertical"
                 "horizontal")]
    (cond-> {:role "tablist"
             :aria-orientation orient}
      (:tabs/aria-label props)
      (assoc :aria-label (:tabs/aria-label props))
      (:tabs/id state)
      (assoc :data-tabs-id (:tabs/id state)))))

(defn build-tab-attrs
  "Builds WAI-ARIA tab button attributes (no aria-controls per modern guide)."
  [state item]
  (let [tid (:tab/id item)
        active? (= tid (:tabs/active-id state))
        focus? (= tid (or (:tabs/focused-id state) (:tabs/active-id state)))
        dis? (boolean (:tab/disabled? item))]
    {:id (tab-dom-id (:tabs/id state) tid)
     :type "button"
     :role "tab"
     :disabled dis?
     :aria-selected active?
     :tab-index (if (and focus? (not dis?)) 0 -1)
     :data-state (if active? "active" "inactive")}))

(defn build-panel-attrs
  "Builds tabpanel attributes; keeps tabindex=0 only on active panel."
  [state item]
  (let [tid (:tab/id item)
        active? (= tid (:tabs/active-id state))]
    (cond-> {:id (panel-dom-id (:tabs/id state) tid)
             :role "tabpanel"
             :aria-labelledby (tab-dom-id (:tabs/id state) tid)
             :data-state (if active? "active" "inactive")}
      active? (assoc :tab-index 0)
      (not active?) (assoc :hidden true))))

(defn valid-state?
  "Validates a state map against TabsState."
  [state]
  (m/validate TabsState state))
