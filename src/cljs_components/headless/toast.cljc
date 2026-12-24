(ns cljs-components.headless.toast
  "Pure .cljc bounded FIFO toast queue state machine and ARIA builders."
  (:require [malli.core :as m]))

(def ToastTone
  "Supported semantic toast tones."
  [:enum :info :success :warning :danger])

(def ToastItem
  "Open Malli schema for an individual toast notification."
  [:map {:closed false}
   [:toast/id :any]
   [:toast/tone ToastTone]
   [:toast/title {:optional true} :string]
   [:toast/description {:optional true} :string]
   [:toast/duration-ms {:optional true} [:maybe [:int {:min 0}]]]
   [:toast/paused? :boolean]
   [:toast/action-label {:optional true} :string]])

(def ToastQueueState
  "Open Malli schema for a bounded FIFO toast queue."
  [:map {:closed false}
   [:toast/items [:vector ToastItem]]
   [:toast/max-toasts [:int {:min 1}]]
   [:toast/default-duration-ms [:int {:min 0}]]])

(def ^:private valid-tones
  #{:info :success :warning :danger})

(defn- normalize-tone
  [tone]
  (if (contains? valid-tones tone) tone :info))

(defn- normalize-duration
  [{:toast/keys [duration-ms] :as toast-spec} default-ms]
  (if (contains? toast-spec :toast/duration-ms)
    (when (and (number? duration-ms) (pos? duration-ms)) (long duration-ms))
    (when (pos? default-ms) (long default-ms))))

(defn normalize-toast
  "Normalizes an open-map toast spec into canonical :toast/* shape."
  [{:toast/keys [id tone paused?] :as toast-spec} default-ms]
  (merge toast-spec
         {:toast/id id
          :toast/tone (normalize-tone tone)
          :toast/duration-ms (normalize-duration toast-spec default-ms)
          :toast/paused? (boolean paused?)}))

(defn init-state
  "Constructs initial bounded FIFO toast queue state."
  [{:toast/keys [max-toasts default-duration-ms items]}]
  (let [max-n (if (and (number? max-toasts) (pos? max-toasts))
                (long max-toasts) 5)
        def-ms (if (and (number? default-duration-ms)
                        (not (neg? default-duration-ms)))
                 (long default-duration-ms) 5000)
        norm (mapv #(normalize-toast % def-ms) (or items []))]
    {:toast/items (if (> (count norm) max-n)
                    (vec (take-last max-n norm))
                    norm)
     :toast/max-toasts max-n
     :toast/default-duration-ms def-ms}))

(defn- timer-fx
  [{:toast/keys [id duration-ms paused?]}]
  (when (and (not paused?) (number? duration-ms) (pos? duration-ms))
    [[:fx/schedule-timer id duration-ms]]))

(defn enqueue
  "Appends toast to FIFO queue, evicting oldest beyond :toast/max-toasts."
  [{:toast/keys [default-duration-ms items max-toasts] :as state} toast-spec]
  (let [item (normalize-toast toast-spec default-duration-ms)
        {:toast/keys [id]} item
        tid id
        existed? (some (fn [{:toast/keys [id]}] (= tid id)) items)
        base (vec (remove (fn [{:toast/keys [id]}] (= tid id)) items))
        appended (conj base item)
        overflow (max 0 (- (count appended) max-toasts))
        dropped (subvec appended 0 overflow)
        kept (subvec appended overflow)
        cancel-fx (cond-> (mapv (fn [{:toast/keys [id]}]
                                  [:fx/cancel-timer id])
                                dropped)
                    existed? (conj [:fx/cancel-timer tid]))]
    {:state (assoc state :toast/items kept)
     :effects (vec (concat cancel-fx (timer-fx item)))}))

(defn dismiss
  "Removes toast-id from queue and cancels its auto-dismiss timer."
  [{:toast/keys [items] :as state} toast-id]
  (let [kept (vec (remove (fn [{:toast/keys [id]}] (= toast-id id)) items))
        removed? (< (count kept) (count items))]
    {:state (assoc state :toast/items kept)
     :effects (if removed? [[:fx/cancel-timer toast-id]] [])}))

(defn clear
  "Clears all queued toasts and cancels all pending timers."
  [{:toast/keys [items] :as state}]
  (let [fx (mapv (fn [{:toast/keys [id]}] [:fx/cancel-timer id]) items)]
    {:state (assoc state :toast/items [])
     :effects fx}))

(defn- update-toast
  [{:toast/keys [items]} toast-id f]
  (mapv (fn [{:toast/keys [id] :as item}]
          (if (= toast-id id) (f item) item))
        items))

(defn pause
  "Pauses auto-dismiss for toast-id and cancels its timer."
  [{:toast/keys [items] :as state} toast-id]
  (let [{:toast/keys [paused?] :as hit}
        (some (fn [{:toast/keys [id] :as item}]
                (when (= toast-id id) item))
              items)]
    (if (and hit (not paused?))
      {:state (assoc state :toast/items
                     (update-toast state toast-id
                                   #(assoc % :toast/paused? true)))
       :effects [[:fx/cancel-timer toast-id]]}
      {:state state :effects []})))

(defn resume
  "Resumes auto-dismiss for toast-id and reschedules its timer."
  [{:toast/keys [items] :as state} toast-id]
  (let [{:toast/keys [paused?] :as hit}
        (some (fn [{:toast/keys [id] :as item}]
                (when (= toast-id id) item))
              items)]
    (if (and hit paused?)
      (let [resumed (assoc hit :toast/paused? false)]
        {:state (assoc state :toast/items
                       (update-toast state toast-id (constantly resumed)))
         :effects (vec (timer-fx resumed))})
      {:state state :effects []})))

(defn on-item-key-down
  "Pure key handler on a focused toast item; bare Escape dismisses."
  [toast-id key-evt]
  (let [k (if (string? key-evt) key-evt (:key key-evt))
        mod? (and (map? key-evt)
                  (or (:ctrl? key-evt) (:meta? key-evt)
                      (:alt? key-evt) (:shift? key-evt)))]
    (if (and (= "Escape" k) (not mod?))
      {:dismiss? true :toast-id toast-id :prevent-default? true}
      {:dismiss? false :toast-id nil :prevent-default? false})))

(defn toast-role
  "Returns ARIA role: alert for :danger, status for info/success/warning."
  [tone]
  (if (= :danger tone) "alert" "status"))

(defn toast-live
  "Returns ARIA live politeness: assertive for :danger, else polite."
  [tone]
  (if (= :danger tone) "assertive" "polite"))

(defn build-viewport-attrs
  "Builds container attributes for the toast viewport."
  [{:toast/keys [items]} {:toast/keys [aria-label viewport-id]}]
  (let [cnt (count items)]
    (cond-> {:aria-label (or aria-label "Notifications")
             :data-count (str cnt)
             :data-state (if (pos? cnt) "active" "empty")}
      viewport-id (assoc :id viewport-id))))

(defn build-item-attrs
  "Builds ARIA and data attributes for a single toast item."
  [{:toast/keys [id tone paused?]}]
  (let [t (normalize-tone tone)]
    {:id (str "cc-toast-" id)
     :role (toast-role t)
     :aria-live (toast-live t)
     :aria-atomic "true"
     :data-tone (name t)
     :data-state (if (boolean paused?) "paused" "open")}))

(defn valid-state?
  "Validates a state map against ToastQueueState."
  [state]
  (m/validate ToastQueueState state))
