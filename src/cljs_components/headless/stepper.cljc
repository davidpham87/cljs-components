(ns cljs-components.headless.stepper
  "Pure .cljc stepper state machine with linear/non-linear guards."
  (:require [malli.core :as m]))

(def StepItem
  "Open Malli schema for a stepper step definition."
  [:map {:closed false}
   [:step/id :any]
   [:step/label :string]
   [:step/description {:optional true} :string]
   [:step/disabled? {:optional true} :boolean]
   [:step/error? {:optional true} :boolean]])

(def StepperState
  "Open Malli schema for isolated stepper state."
  [:map {:closed false}
   [:stepper/id :string]
   [:stepper/current-idx [:int {:min 0}]]
   [:stepper/linear? :boolean]
   [:stepper/completed-ids [:set :any]]
   [:stepper/error-ids [:set :any]]
   [:stepper/last-external :any]])

(defn- clamp-idx
  [idx n]
  (if (pos? n) (max 0 (min (dec n) (long idx))) 0))

(defn init-state
  "Constructs initial stepper state from open-map props."
  [{:stepper/keys [id steps current-idx default-idx linear?
                   completed-ids error-ids]}]
  (let [raw-idx (or current-idx default-idx 0)]
    {:stepper/id (or id "cc-stepper")
     :stepper/current-idx (clamp-idx raw-idx (count (vec (or steps []))))
     :stepper/linear? (boolean linear?)
     :stepper/completed-ids (set (or completed-ids #{}))
     :stepper/error-ids (set (or error-ids #{}))
     :stepper/last-external current-idx}))

(defn step-has-error?
  "Returns true when step at idx is marked as errored."
  [{:stepper/keys [error-ids]} {:step/keys [id error?]}]
  (boolean (or error? (contains? error-ids id))))

(defn step-status
  "Derives :error, :current, :completed, or :upcoming for step at idx."
  [{:stepper/keys [current-idx completed-ids] :as state}
   {:step/keys [id] :as step} idx]
  (cond
    (step-has-error? state step) :error
    (= idx current-idx) :current
    (or (contains? completed-ids id)
        (< idx current-idx)) :completed
    :else :upcoming))

(defn can-go-to?
  "Pure guard checking if transition to target-idx is permitted."
  [{:stepper/keys [current-idx linear? completed-ids] :as state}
   steps target-idx]
  (let [n (count steps)
        {:step/keys [disabled? id]} (nth steps target-idx nil)]
    (boolean
     (and (integer? target-idx)
          (<= 0 target-idx (dec n))
          (not disabled?)
          (or (not linear?)
              (<= target-idx current-idx)
              (and (= target-idx (inc current-idx))
                   (not (step-has-error? state (nth steps current-idx))))
              (contains? completed-ids id))))))

(defn can-advance?
  "Returns true when advancing to the next step is allowed."
  [{:stepper/keys [current-idx] :as state} steps]
  (can-go-to? state steps (inc current-idx)))

(defn can-retreat?
  "Returns true when stepping back to the previous step is allowed."
  [{:stepper/keys [current-idx] :as state} steps]
  (can-go-to? state steps (dec current-idx)))

(defn go-to
  "Transitions to target-idx when permitted by guards."
  [{:stepper/keys [current-idx] :as state} steps target-idx]
  (if (can-go-to? state steps target-idx)
    (let [cur current-idx
          {:step/keys [id] :as cur-step} (nth steps cur)]
      (cond-> (assoc state :stepper/current-idx target-idx)
        (and (> target-idx cur) (not (step-has-error? state cur-step)))
        (update :stepper/completed-ids conj id)))
    state))

(defn go-next
  "Advances one step forward if permitted."
  [{:stepper/keys [current-idx] :as state} steps]
  (go-to state steps (inc current-idx)))

(defn go-prev
  "Moves one step backward if permitted."
  [{:stepper/keys [current-idx] :as state} steps]
  (go-to state steps (dec current-idx)))

(defn mark-completed
  "Marks step-id as completed."
  [state step-id]
  (update state :stepper/completed-ids conj step-id))

(defn mark-error
  "Sets or clears error status for step-id."
  [state step-id error?]
  (update state :stepper/error-ids (if error? conj disj) step-id))

(defn reconcile-external
  "Syncs controlled external :stepper/current-idx when it changes."
  [{:stepper/keys [last-external] :as state} steps ext-idx]
  (if (= ext-idx last-external)
    state
    (assoc state
           :stepper/current-idx (clamp-idx (or ext-idx 0) (count steps))
           :stepper/last-external ext-idx)))

(defn build-root-attrs
  "Builds <nav> wrapper attributes for stepper."
  [_state {:stepper/keys [orientation aria-label]}]
  {:aria-label (or aria-label "Steps")
   :data-orientation (if (= :vertical orientation) "vertical" "horizontal")})

(defn build-step-attrs
  "Builds <li> attributes with aria-current=step on current item."
  [state step idx]
  (let [st-kw (step-status state step idx)]
    (cond-> {:data-state (name st-kw)}
      (= :current st-kw) (assoc :aria-current "step"))))

(defn build-trigger-attrs
  "Builds step trigger button attributes."
  [state steps step idx]
  (let [st-kw (step-status state step idx)
        allowed? (can-go-to? state steps idx)]
    (cond-> {:type "button"
             :disabled (not allowed?)
             :data-state (name st-kw)}
      (= :current st-kw) (assoc :aria-current "step"))))

(defn valid-state?
  "Validates a state map against StepperState."
  [state]
  (m/validate StepperState state))
