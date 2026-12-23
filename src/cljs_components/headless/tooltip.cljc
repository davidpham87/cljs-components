(ns cljs-components.headless.tooltip
  "Pure .cljc WCAG 1.4.13 hoverable/dismissible tooltip state machine."
  (:require [malli.core :as m]))

(def Placement
  "Supported tooltip placement keywords."
  [:enum :top :bottom :start :end])

(def TooltipState
  "Open Malli schema for isolated tooltip state."
  [:map {:closed false}
   [:tooltip/id :string]
   [:tooltip/open? :boolean]
   [:tooltip/placement Placement]
   [:tooltip/trigger-hovered? :boolean]
   [:tooltip/content-hovered? :boolean]
   [:tooltip/focused? :boolean]
   [:tooltip/dismissed? :boolean]
   [:tooltip/open-delay-ms [:int {:min 0}]]
   [:tooltip/close-delay-ms [:int {:min 0}]]])

(def ^:private valid-placements
  #{:top :bottom :start :end})

(defn content-id
  "Deterministic DOM id for the tooltip content element."
  [id]
  (str id "-content"))

(defn- normalize-placement
  [p]
  (if (contains? valid-placements p) p :top))

(defn- non-neg-ms
  [v default-ms]
  (if (and (number? v) (not (neg? v)))
    (long v)
    default-ms))

(defn init-state
  "Constructs initial tooltip state with open/close delays."
  [props]
  {:tooltip/id (or (:tooltip/id props) "cc-tooltip")
   :tooltip/open? (boolean (:tooltip/default-open? props))
   :tooltip/placement (normalize-placement (:tooltip/placement props))
   :tooltip/trigger-hovered? false
   :tooltip/content-hovered? false
   :tooltip/focused? false
   :tooltip/dismissed? false
   :tooltip/open-delay-ms (non-neg-ms (:tooltip/open-delay-ms props) 300)
   :tooltip/close-delay-ms (non-neg-ms (:tooltip/close-delay-ms props) 100)})

(defn- engaged?
  [state]
  (or (:tooltip/trigger-hovered? state)
      (:tooltip/content-hovered? state)
      (:tooltip/focused? state)))

(defn- schedule-or-open
  [state]
  (let [ms (:tooltip/open-delay-ms state)]
    (if (pos? ms)
      {:state state :effects [[:fx/cancel-close] [:fx/schedule-open ms]]}
      {:state (assoc state :tooltip/open? true)
       :effects [[:fx/cancel-open] [:fx/cancel-close]]})))

(defn- schedule-or-close
  [state]
  (let [ms (:tooltip/close-delay-ms state)]
    (if (pos? ms)
      {:state state :effects [[:fx/cancel-open] [:fx/schedule-close ms]]}
      {:state (assoc state :tooltip/open? false)
       :effects [[:fx/cancel-open] [:fx/cancel-close]]})))

(defn on-trigger-enter
  "Handles pointer entering the trigger element."
  [state]
  (let [s1 (assoc state :tooltip/trigger-hovered? true
                  :tooltip/dismissed? false)]
    (if (:tooltip/open? s1)
      {:state s1 :effects [[:fx/cancel-close]]}
      (schedule-or-open s1))))

(defn on-trigger-leave
  "Handles pointer leaving the trigger element."
  [state]
  (let [s1 (assoc state :tooltip/trigger-hovered? false)]
    (if (engaged? s1)
      {:state s1 :effects []}
      (schedule-or-close s1))))

(defn on-content-enter
  "Handles pointer entering tooltip content (WCAG 1.4.13 hoverable)."
  [state]
  (let [s1 (assoc state :tooltip/content-hovered? true)]
    {:state s1 :effects [[:fx/cancel-close]]}))

(defn on-content-leave
  "Handles pointer leaving tooltip content."
  [state]
  (let [s1 (assoc state :tooltip/content-hovered? false)]
    (if (engaged? s1)
      {:state s1 :effects []}
      (schedule-or-close s1))))

(defn on-focus
  "Handles trigger focus; opens tooltip immediately."
  [state]
  {:state (assoc state :tooltip/focused? true
                 :tooltip/dismissed? false
                 :tooltip/open? true)
   :effects [[:fx/cancel-open] [:fx/cancel-close]]})

(defn on-blur
  "Handles trigger blur; closes immediately unless hovered."
  [state]
  (let [s1 (assoc state :tooltip/focused? false)]
    (if (engaged? s1)
      {:state s1 :effects []}
      {:state (assoc s1 :tooltip/open? false)
       :effects [[:fx/cancel-open] [:fx/cancel-close]]})))

(defn on-open-timer
  "Completes delayed open if still engaged and not dismissed."
  [state]
  (if (and (engaged? state) (not (:tooltip/dismissed? state)))
    {:state (assoc state :tooltip/open? true) :effects []}
    {:state state :effects []}))

(defn on-close-timer
  "Completes delayed close if no longer engaged."
  [state]
  (if (engaged? state)
    {:state state :effects []}
    {:state (assoc state :tooltip/open? false) :effects []}))

(defn on-escape
  "Dismisses tooltip via Escape without moving focus (WCAG 1.4.13)."
  [state]
  {:state (assoc state :tooltip/open? false :tooltip/dismissed? true)
   :effects [[:fx/cancel-open] [:fx/cancel-close]]})

(defn build-trigger-attrs
  "Builds trigger wrapper attributes linking aria-describedby while open."
  [state _props]
  (let [id (:tooltip/id state)
        open? (boolean (:tooltip/open? state))]
    (cond-> {:data-state (if open? "open" "closed")}
      open? (assoc :aria-describedby (content-id id)))))

(defn build-content-attrs
  "Builds role=tooltip element attributes."
  [state _props]
  (let [id (:tooltip/id state)
        open? (boolean (:tooltip/open? state))
        place (normalize-placement (:tooltip/placement state))]
    (cond-> {:id (content-id id)
             :role "tooltip"
             :data-state (if open? "open" "closed")
             :data-placement (name place)}
      (not open?) (assoc :hidden true))))

(defn valid-state?
  "Validates a state map against TooltipState."
  [state]
  (m/validate TooltipState state))
