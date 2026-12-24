(ns cljs-components.headless.accordion
  "Pure .cljc WAI-ARIA accordion state machine composing headless.roving."
  (:require [cljs-components.headless.roving :as roving]
            [malli.core :as m]))

(def ^:private roving-opts
  {:id-key :item/id :disabled-key :item/disabled? :orientation :vertical})

(def AccordionState
  "Open Malli schema for a headless accordion instance."
  [:map {:closed false}
   [:accordion/id :string]
   [:accordion/expanded [:set :any]]
   [:accordion/focused-id :any]
   [:accordion/multiple? :boolean]
   [:accordion/collapsible? :boolean]
   [:accordion/last-external :any]])

(defn- key-str
  [item-id]
  (if (keyword? item-id)
    (if-let [ns-part (namespace item-id)]
      (str ns-part "-" (name item-id))
      (name item-id))
    (str item-id)))

(defn trigger-dom-id
  "Deterministic DOM id for an accordion trigger button."
  [acc-id item-id]
  (str acc-id "-trigger-" (key-str item-id)))

(defn panel-dom-id
  "Deterministic DOM id for an accordion region panel."
  [acc-id item-id]
  (str acc-id "-panel-" (key-str item-id)))

(defn expanded?
  "Returns true when item-id is currently expanded."
  [{:accordion/keys [expanded]} item-id]
  (contains? expanded item-id))

(defn init-state
  "Constructs initial accordion state from props."
  [{:accordion/keys [id items multiple? collapsible? expanded default-expanded]
    :as props}]
  (let [norm-items (or items [])
        mult? (boolean multiple?)
        coll? (if (contains? props :accordion/collapsible?)
                (boolean collapsible?)
                true)
        raw (or expanded default-expanded [])
        exp-set (set (if mult? raw (take 1 raw)))]
    {:accordion/id (or id "cc-accordion")
     :accordion/expanded exp-set
     :accordion/focused-id (roving/first-enabled-id norm-items roving-opts)
     :accordion/multiple? mult?
     :accordion/collapsible? coll?
     :accordion/last-external expanded}))

(defn- disabled-item?
  [items item-id]
  (boolean (some (fn [{:item/keys [id disabled?]}]
                   (and (= item-id id) disabled?))
                 items)))

(defn toggle-item
  "Toggles item-id respecting :multiple?, :collapsible?, and disabled flags."
  [{:accordion/keys [expanded multiple? collapsible?] :as state} items item-id]
  (if (disabled-item? items item-id)
    state
    (let [open? (contains? expanded item-id)
          nxt (cond
                (and open? (not multiple?) (not collapsible?)) expanded
                open? (disj expanded item-id)
                multiple? (conj expanded item-id)
                :else #{item-id})]
      (assoc state
             :accordion/expanded nxt
             :accordion/focused-id item-id))))

(defn reconcile-external
  "Syncs external :accordion/expanded collection when changed."
  [{:accordion/keys [last-external multiple?] :as state} ext-expanded]
  (if (= ext-expanded last-external)
    state
    (let [raw (or ext-expanded [])
          exp-set (set (if multiple? raw (take 1 raw)))]
      (assoc state
             :accordion/expanded exp-set
             :accordion/last-external ext-expanded))))

(defn on-key-down
  "Pure vertical roving handler; returns {:state :focus-id :prevent-default?}."
  [{:accordion/keys [focused-id] :as state} items key-name]
  (let [cur (or focused-id (roving/first-enabled-id items roving-opts))
        target (roving/move items cur key-name roving-opts)]
    (cond
      target
      {:state (assoc state :accordion/focused-id target)
       :focus-id target
       :prevent-default? true}
      (#{"Enter" " "} key-name)
      {:state (if (some? cur) (toggle-item state items cur) state)
       :focus-id cur
       :prevent-default? true}
      :else
      {:state state :focus-id nil :prevent-default? false})))

(defn build-trigger-attrs
  "Builds WAI-ARIA attributes for an accordion trigger <button>."
  [{aid :accordion/id :as state} {iid :item/id dis? :item/disabled?}]
  (let [open? (expanded? state iid)]
    {:id (trigger-dom-id aid iid)
     :type "button"
     :disabled (boolean dis?)
     :aria-expanded open?
     :aria-controls (panel-dom-id aid iid)
     :data-state (if open? "open" "closed")}))

(defn build-panel-attrs
  "Builds WAI-ARIA attributes for an accordion region panel."
  [{aid :accordion/id :as state} {iid :item/id}]
  (let [open? (expanded? state iid)]
    (cond-> {:id (panel-dom-id aid iid)
             :role "region"
             :aria-labelledby (trigger-dom-id aid iid)
             :data-state (if open? "open" "closed")}
      (not open?) (assoc :hidden true))))

(defn valid-state?
  "Validates a state map against AccordionState."
  [state]
  (m/validate AccordionState state))
