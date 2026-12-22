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
  [props]
  (let [open? (if (some? (:card/default-expanded? props))
                (boolean (:card/default-expanded? props))
                true)]
    {:card/id (or (:card/id props) "cc-card")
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
  [state props]
  {:type "button"
   :aria-expanded (boolean (:card/expanded? state))
   :aria-controls (panel-id (:card/id state))
   :disabled (boolean (:card/disabled? props))})

(defn build-panel-attrs
  "Builds panel attributes synchronized with expanded state."
  [state]
  {:id (panel-id (:card/id state))
   :hidden (not (:card/expanded? state))})

(defn build-slot-state
  "Builds semantic data-state attr for card slots."
  [state]
  {:data-state (if (:card/expanded? state) "open" "closed")})

(defn valid-state?
  "Validates state against CardState."
  [state]
  (m/validate CardState state))
