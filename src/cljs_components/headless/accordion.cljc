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
  [state item-id]
  (contains? (:accordion/expanded state) item-id))

(defn init-state
  "Constructs initial accordion state from props."
  [props]
  (let [items (or (:accordion/items props) [])
        mult? (boolean (:accordion/multiple? props))
        coll? (if (contains? props :accordion/collapsible?)
                (boolean (:accordion/collapsible? props))
                true)
        raw (or (:accordion/expanded props)
                (:accordion/default-expanded props)
                [])
        exp-set (set (if mult? raw (take 1 raw)))]
    {:accordion/id (or (:accordion/id props) "cc-accordion")
     :accordion/expanded exp-set
     :accordion/focused-id (roving/first-enabled-id items roving-opts)
     :accordion/multiple? mult?
     :accordion/collapsible? coll?
     :accordion/last-external (:accordion/expanded props)}))

(defn- disabled-item?
  [items item-id]
  (boolean (some #(and (= item-id (:item/id %)) (:item/disabled? %)) items)))

(defn toggle-item
  "Toggles item-id respecting :multiple?, :collapsible?, and disabled flags."
  [state items item-id]
  (if (disabled-item? items item-id)
    state
    (let [exp (:accordion/expanded state)
          open? (contains? exp item-id)
          mult? (:accordion/multiple? state)
          coll? (:accordion/collapsible? state)
          nxt (cond
                (and open? (not mult?) (not coll?)) exp
                open? (disj exp item-id)
                mult? (conj exp item-id)
                :else #{item-id})]
      (assoc state
             :accordion/expanded nxt
             :accordion/focused-id item-id))))

(defn reconcile-external
  "Syncs external :accordion/expanded collection when changed."
  [state ext-expanded]
  (if (= ext-expanded (:accordion/last-external state))
    state
    (let [raw (or ext-expanded [])
          exp-set (set (if (:accordion/multiple? state) raw (take 1 raw)))]
      (assoc state
             :accordion/expanded exp-set
             :accordion/last-external ext-expanded))))

(defn on-key-down
  "Pure vertical roving handler; returns {:state :focus-id :prevent-default?}."
  [state items key-name]
  (let [cur (or (:accordion/focused-id state)
                (roving/first-enabled-id items roving-opts))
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
  [state item]
  (let [iid (:item/id item)
        aid (:accordion/id state)
        open? (expanded? state iid)
        dis? (boolean (:item/disabled? item))]
    {:id (trigger-dom-id aid iid)
     :type "button"
     :disabled dis?
     :aria-expanded open?
     :aria-controls (panel-dom-id aid iid)
     :data-state (if open? "open" "closed")}))

(defn build-panel-attrs
  "Builds WAI-ARIA attributes for an accordion region panel."
  [state item]
  (let [iid (:item/id item)
        aid (:accordion/id state)
        open? (expanded? state iid)]
    (cond-> {:id (panel-dom-id aid iid)
             :role "region"
             :aria-labelledby (trigger-dom-id aid iid)
             :data-state (if open? "open" "closed")}
      (not open?) (assoc :hidden true))))

(defn valid-state?
  "Validates a state map against AccordionState."
  [state]
  (m/validate AccordionState state))
