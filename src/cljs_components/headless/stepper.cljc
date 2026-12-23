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
  [props]
  (let [steps (vec (or (:stepper/steps props) []))
        raw-idx (or (:stepper/current-idx props)
                    (:stepper/default-idx props)
                    0)]
    {:stepper/id (or (:stepper/id props) "cc-stepper")
     :stepper/current-idx (clamp-idx raw-idx (count steps))
     :stepper/linear? (boolean (:stepper/linear? props))
     :stepper/completed-ids (set (or (:stepper/completed-ids props) #{}))
     :stepper/error-ids (set (or (:stepper/error-ids props) #{}))
     :stepper/last-external (:stepper/current-idx props)}))

(defn step-has-error?
  "Returns true when step at idx is marked as errored."
  [state step]
  (boolean (or (:step/error? step)
               (contains? (:stepper/error-ids state) (:step/id step)))))

(defn step-status
  "Derives :error, :current, :completed, or :upcoming for step at idx."
  [state step idx]
  (cond
    (step-has-error? state step) :error
    (= idx (:stepper/current-idx state)) :current
    (or (contains? (:stepper/completed-ids state) (:step/id step))
        (< idx (:stepper/current-idx state))) :completed
    :else :upcoming))

(defn can-go-to?
  "Pure guard checking if transition to target-idx is permitted."
  [state steps target-idx]
  (let [n (count steps)
        cur (:stepper/current-idx state)]
    (boolean
     (and (integer? target-idx)
          (<= 0 target-idx (dec n))
          (not (:step/disabled? (nth steps target-idx)))
          (or (not (:stepper/linear? state))
              (<= target-idx cur)
              (and (= target-idx (inc cur))
                   (not (step-has-error? state (nth steps cur))))
              (contains? (:stepper/completed-ids state)
                         (:step/id (nth steps target-idx))))))))

(defn can-advance?
  "Returns true when advancing to the next step is allowed."
  [state steps]
  (can-go-to? state steps (inc (:stepper/current-idx state))))

(defn can-retreat?
  "Returns true when stepping back to the previous step is allowed."
  [state steps]
  (can-go-to? state steps (dec (:stepper/current-idx state))))

(defn go-to
  "Transitions to target-idx when permitted by guards."
  [state steps target-idx]
  (if (can-go-to? state steps target-idx)
    (let [cur (:stepper/current-idx state)
          cur-id (:step/id (nth steps cur))]
      (cond-> (assoc state :stepper/current-idx target-idx)
        (and (> target-idx cur) (not (step-has-error? state (nth steps cur))))
        (update :stepper/completed-ids conj cur-id)))
    state))

(defn go-next
  "Advances one step forward if permitted."
  [state steps]
  (go-to state steps (inc (:stepper/current-idx state))))

(defn go-prev
  "Moves one step backward if permitted."
  [state steps]
  (go-to state steps (dec (:stepper/current-idx state))))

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
  [state steps ext-idx]
  (if (= ext-idx (:stepper/last-external state))
    state
    (assoc state
           :stepper/current-idx (clamp-idx (or ext-idx 0) (count steps))
           :stepper/last-external ext-idx)))

(defn build-root-attrs
  "Builds <nav> wrapper attributes for stepper."
  [_state props]
  (let [orient (if (= :vertical (:stepper/orientation props))
                 "vertical"
                 "horizontal")]
    {:aria-label (or (:stepper/aria-label props) "Steps")
     :data-orientation orient}))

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
