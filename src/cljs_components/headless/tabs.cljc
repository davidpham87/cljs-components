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
  [{:tabs/keys [id items active-id default-active-id activation]}]
  (let [ids (enabled-ids items)
        valid-ids (set ids)
        raw-active (or active-id default-active-id)
        active (if (contains? valid-ids raw-active) raw-active (first ids))
        act-mode (if (= :manual activation) :manual :auto)]
    {:tabs/id (or id "cc-tabs")
     :tabs/active-id active
     :tabs/focused-id active
     :tabs/activation act-mode
     :tabs/last-external active-id}))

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
  [{:tabs/keys [last-external] :as state} items ext-id]
  (if (= ext-id last-external)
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
  [{:tabs/keys [activation] :as state} items cur dir]
  (let [nxt (next-enabled-id items cur dir)
        s1 (assoc state :tabs/focused-id nxt)
        s2 (if (= :auto activation)
             (assoc s1 :tabs/active-id nxt)
             s1)]
    {:state s2 :focus-id nxt :prevent-default? true}))

(defn on-key-down
  "Pure keyboard transition returning {:state :focus-id :prevent-default?}."
  [{:tabs/keys [focused-id active-id activation] :as state}
   items key-name orientation]
  (let [cur (or focused-id active-id)
        dir (key->dir key-name orientation)]
    (cond
      dir (move-focus state items cur dir)
      (and (= :manual activation) (#{"Enter" " "} key-name))
      {:state (select-tab state items cur) :focus-id cur :prevent-default? true}
      :else {:state state :focus-id nil :prevent-default? false})))

(defn build-tablist-attrs
  "Builds ARIA tablist container attributes."
  [{:tabs/keys [id]} {:tabs/keys [orientation aria-label]}]
  (let [orient (if (= :vertical orientation) "vertical" "horizontal")]
    (cond-> {:role "tablist"
             :aria-orientation orient}
      aria-label (assoc :aria-label aria-label)
      id (assoc :data-tabs-id id))))

(defn build-tab-attrs
  "Builds WAI-ARIA tab button attributes (no aria-controls per modern guide)."
  [{:tabs/keys [id active-id focused-id]}
   {tid :tab/id disabled? :tab/disabled?}]
  (let [active? (= tid active-id)
        focus? (= tid (or focused-id active-id))
        dis? (boolean disabled?)]
    {:id (tab-dom-id id tid)
     :type "button"
     :role "tab"
     :disabled dis?
     :aria-selected active?
     :tab-index (if (and focus? (not dis?)) 0 -1)
     :data-state (if active? "active" "inactive")}))

(defn build-panel-attrs
  "Builds tabpanel attributes; keeps tabindex=0 only on active panel."
  [{:tabs/keys [id active-id]} {tid :tab/id}]
  (let [active? (= tid active-id)]
    (cond-> {:id (panel-dom-id id tid)
             :role "tabpanel"
             :aria-labelledby (tab-dom-id id tid)
             :data-state (if active? "active" "inactive")}
      active? (assoc :tab-index 0)
      (not active?) (assoc :hidden true))))

(defn valid-state?
  "Validates a state map against TabsState."
  [state]
  (m/validate TabsState state))
