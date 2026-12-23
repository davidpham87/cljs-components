(ns cljs-components.headless.popover
  "Pure .cljc state machine, placement, and ARIA builders for popover."
  (:require [malli.core :as m]))

(def Placement
  "Supported popover placement keywords."
  [:enum :top :bottom :start :end])

(def PopoverState
  "Open Malli schema for isolated popover state."
  [:map {:closed false}
   [:popover/id :string]
   [:popover/open? :boolean]
   [:popover/placement Placement]
   [:popover/light-dismiss? :boolean]
   [:popover/last-external :any]])

(def ^:private valid-placements
  #{:top :bottom :start :end})

(defn trigger-id
  "Deterministic DOM id for the popover trigger button."
  [id]
  (str id "-trigger"))

(defn content-id
  "Deterministic DOM id for the popover content panel."
  [id]
  (str id "-content"))

(defn- normalize-placement
  [p]
  (if (contains? valid-placements p) p :bottom))

(defn init-state
  "Constructs initial popover state from open-map props."
  [props]
  {:popover/id (or (:popover/id props) "cc-popover")
   :popover/open? (boolean (or (:popover/open? props)
                               (:popover/default-open? props)))
   :popover/placement (normalize-placement (:popover/placement props))
   :popover/light-dismiss? (not= false (:popover/light-dismiss? props))
   :popover/last-external (:popover/open? props)})

(defn open-popover
  "Transitions popover state to open."
  [state]
  (assoc state :popover/open? true))

(defn close-popover
  "Transitions popover state to closed."
  [state]
  (assoc state :popover/open? false))

(defn toggle-popover
  "Toggles popover open state."
  [state]
  (update state :popover/open? not))

(defn reconcile-external
  "Syncs controlled external :popover/open? when it changes."
  [state ext-open?]
  (if (= ext-open? (:popover/last-external state))
    state
    (assoc state
           :popover/open? (boolean ext-open?)
           :popover/last-external ext-open?)))

(defn on-key-down
  "Pure keyboard transition; Escape closes and restores trigger focus."
  [state key-name]
  (if (and (= "Escape" key-name) (:popover/open? state))
    {:state (close-popover state)
     :close? true
     :restore-focus? true
     :prevent-default? true}
    {:state state
     :close? false
     :restore-focus? false
     :prevent-default? false}))

(defn on-outside-interact
  "Pure light-dismiss transition when interacting outside the popover."
  [state]
  (if (and (:popover/open? state) (:popover/light-dismiss? state))
    {:state (close-popover state) :close? true}
    {:state state :close? false}))

(defn build-trigger-attrs
  "Builds accessible trigger button attributes linked to content panel."
  [state props]
  (let [id (:popover/id state)
        open? (boolean (:popover/open? state))
        popup (or (:popover/haspopup props) "dialog")]
    (cond-> {:id (trigger-id id)
             :type "button"
             :aria-expanded open?
             :aria-controls (content-id id)
             :aria-haspopup popup
             :data-state (if open? "open" "closed")}
      (:popover/disabled? props) (assoc :disabled true)
      (:popover/aria-label props)
      (assoc :aria-label (:popover/aria-label props)))))

(defn build-content-attrs
  "Builds popover content attributes with native popover=auto|manual."
  [state props]
  (let [id (:popover/id state)
        open? (boolean (:popover/open? state))
        light? (not= false (:popover/light-dismiss? state))
        place (normalize-placement (:popover/placement state))
        role (or (:popover/role props) "dialog")]
    (cond-> {:id (content-id id)
             :role (if (keyword? role) (name role) role)
             :popover (if light? "auto" "manual")
             :tab-index -1
             :data-state (if open? "open" "closed")
             :data-placement (name place)}
      (not open?) (assoc :hidden true)
      (:popover/aria-label props)
      (assoc :aria-label (:popover/aria-label props))
      (not (:popover/aria-label props))
      (assoc :aria-labelledby (trigger-id id)))))

(defn valid-state?
  "Validates a state map against PopoverState."
  [state]
  (m/validate PopoverState state))
