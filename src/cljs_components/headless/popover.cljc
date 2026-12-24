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
  [{:popover/keys [id open? default-open? placement light-dismiss?]}]
  {:popover/id (or id "cc-popover")
   :popover/open? (boolean (or open? default-open?))
   :popover/placement (normalize-placement placement)
   :popover/light-dismiss? (not= false light-dismiss?)
   :popover/last-external open?})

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
  [{:popover/keys [last-external] :as state} ext-open?]
  (if (= ext-open? last-external)
    state
    (assoc state
           :popover/open? (boolean ext-open?)
           :popover/last-external ext-open?)))

(defn on-key-down
  "Pure keyboard transition; Escape closes and restores trigger focus."
  [{:popover/keys [open?] :as state} key-name]
  (if (and (= "Escape" key-name) open?)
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
  [{:popover/keys [open? light-dismiss?] :as state}]
  (if (and open? light-dismiss?)
    {:state (close-popover state) :close? true}
    {:state state :close? false}))

(defn build-trigger-attrs
  "Builds accessible trigger button attributes linked to content panel."
  [{:popover/keys [id open?]} {:popover/keys [haspopup disabled? aria-label]}]
  (let [is-open? (boolean open?)]
    (cond-> {:id (trigger-id id)
             :type "button"
             :aria-expanded is-open?
             :aria-controls (content-id id)
             :aria-haspopup (or haspopup "dialog")
             :data-state (if is-open? "open" "closed")}
      disabled? (assoc :disabled true)
      aria-label (assoc :aria-label aria-label))))

(defn build-content-attrs
  "Builds popover content attributes with native popover=auto|manual."
  [{:popover/keys [id open? light-dismiss? placement]}
   {:popover/keys [aria-label] pop-role :popover/role}]
  (let [is-open? (boolean open?)
        role (or pop-role "dialog")]
    (cond-> {:id (content-id id)
             :role (if (keyword? role) (name role) role)
             :popover (if (not= false light-dismiss?) "auto" "manual")
             :tab-index -1
             :data-state (if is-open? "open" "closed")
             :data-placement (name (normalize-placement placement))}
      (not is-open?) (assoc :hidden true)
      aria-label (assoc :aria-label aria-label)
      (not aria-label) (assoc :aria-labelledby (trigger-id id)))))

(defn valid-state?
  "Validates a state map against PopoverState."
  [state]
  (m/validate PopoverState state))
