(ns cljs-components.headless.switch
  "Pure .cljc toggle switch state machine, Malli schema, and ARIA builders."
  (:require [clojure.string :as str]
            [malli.core :as m]))

(def SwitchState
  "Open Malli schema for a headless switch instance."
  [:map {:closed false}
   [:switch/id :string]
   [:switch/checked? :boolean]
   [:switch/last-external :any]])

(defn label-id
  "Deterministic DOM id for switch label."
  [id]
  (str id "-label"))

(defn description-id
  "Deterministic DOM id for switch description."
  [id]
  (str id "-desc"))

(defn data-state
  "Returns 'checked' or 'unchecked' for data-state."
  [{:switch/keys [checked?]}]
  (if checked? "checked" "unchecked"))

(defn init-state
  "Constructs initial switch state from props."
  [{:switch/keys [id checked? default-checked?]}]
  {:switch/id (or id "cc-switch")
   :switch/checked? (boolean (or checked? default-checked?))
   :switch/last-external checked?})

(defn toggle
  "Toggles switch state unless disabled."
  ([state]
   (toggle state false))
  ([state disabled?]
   (if disabled?
     state
     (update state :switch/checked? not))))

(defn set-checked
  "Explicitly sets switch checked boolean."
  [state checked?]
  (assoc state :switch/checked? (boolean checked?)))

(defn reconcile-external
  "Syncs external :switch/checked? updates into state."
  [{:switch/keys [last-external] :as state} ext-checked?]
  (if (= ext-checked? last-external)
    state
    (assoc state
           :switch/checked? (boolean ext-checked?)
           :switch/last-external ext-checked?)))

(defn on-key-down
  "Pure keyboard transition for non-button hosts (Space/Enter toggle)."
  [state key-name disabled?]
  (if (and (not disabled?) (#{" " "Enter"} key-name))
    {:state (toggle state false) :prevent-default? true}
    {:state state :prevent-default? false}))

(defn- present?
  [s]
  (and (some? s) (not (str/blank? (str s)))))

(defn build-control-attrs
  "Builds WAI-ARIA <button role='switch'> attribute map."
  [{:switch/keys [id checked?] :as state}
   {:switch/keys [disabled? label description aria-label]}]
  (let [dis? (boolean disabled?)
        base {:id id
              :type "button"
              :role "switch"
              :aria-checked (if checked? "true" "false")
              :disabled dis?
              :data-state (data-state state)}]
    (cond-> base
      (present? label) (assoc :aria-labelledby (label-id id))
      (and (not (present? label)) (present? aria-label))
      (assoc :aria-label aria-label)
      (present? description) (assoc :aria-describedby (description-id id))
      dis? (assoc :data-disabled "true"))))

(defn valid-state?
  "Validates a state map against SwitchState."
  [state]
  (m/validate SwitchState state))
