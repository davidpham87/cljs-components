(ns cljs-components.headless.card
  "Pure .cljc state and ARIA helpers for collapsible cards."
  (:require [malli.core :as m]))

(def CardState
  "Open Malli schema for collapsible card state."
  [:map {:closed false}
   [:card/id :string]
   [:card/expanded? :boolean]])

(defn panel-id
  "Deterministic DOM id for the collapsible card content panel."
  [id]
  (str id "-panel"))

(defn init-state
  "Constructs initial collapsible card state from props."
  [{:card/keys [id default-expanded?]}]
  (let [open? (if (some? default-expanded?)
                (boolean default-expanded?)
                true)]
    {:card/id (or id "cc-card")
     :card/expanded? open?}))

(defn toggle
  "Flips :card/expanded? boolean state."
  [state]
  (update state :card/expanded? not))

(defn set-expanded
  "Sets :card/expanded? explicitly."
  [state open?]
  (assoc state :card/expanded? (boolean open?)))

(defn build-trigger-attrs
  "Builds accessible trigger button attrs inside card heading."
  [{:card/keys [id expanded?]} props]
  {:type "button"
   :aria-expanded (boolean expanded?)
   :aria-controls (panel-id id)
   :disabled (boolean (:card/disabled? props))})

(defn build-panel-attrs
  "Builds panel attributes synchronized with expanded state."
  [{:card/keys [id expanded?]}]
  {:id (panel-id id)
   :hidden (not expanded?)})

(defn build-slot-state
  "Builds semantic data-state attr for card slots."
  [state]
  {:data-state (if (:card/expanded? state) "open" "closed")})

(defn valid-state?
  "Validates state against CardState."
  [state]
  (m/validate CardState state))
