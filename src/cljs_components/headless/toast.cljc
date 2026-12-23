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
  [toast-spec default-ms]
  (if (contains? toast-spec :toast/duration-ms)
    (let [d (:toast/duration-ms toast-spec)]
      (when (and (number? d) (pos? d)) (long d)))
    (when (pos? default-ms) (long default-ms))))

(defn normalize-toast
  "Normalizes an open-map toast spec into canonical :toast/* shape."
  [toast-spec default-ms]
  (let [tone (normalize-tone (:toast/tone toast-spec))
        dur (normalize-duration toast-spec default-ms)]
    (merge toast-spec
           {:toast/id (:toast/id toast-spec)
            :toast/tone tone
            :toast/duration-ms dur
            :toast/paused? (boolean (:toast/paused? toast-spec))})))

(defn init-state
  "Constructs initial bounded FIFO toast queue state."
  [props]
  (let [max-n (let [n (:toast/max-toasts props)]
                (if (and (number? n) (pos? n)) (long n) 5))
        def-ms (let [d (:toast/default-duration-ms props)]
                 (if (and (number? d) (not (neg? d))) (long d) 5000))
        items (mapv #(normalize-toast % def-ms)
                    (or (:toast/items props) []))]
    {:toast/items (if (> (count items) max-n)
                    (vec (take-last max-n items))
                    items)
     :toast/max-toasts max-n
     :toast/default-duration-ms def-ms}))

(defn- timer-fx
  [item]
  (let [d (:toast/duration-ms item)]
    (when (and (not (:toast/paused? item)) (number? d) (pos? d))
      [[:fx/schedule-timer (:toast/id item) d]])))

(defn enqueue
  "Appends toast to FIFO queue, evicting oldest beyond :toast/max-toasts."
  [state toast-spec]
  (let [item (normalize-toast toast-spec (:toast/default-duration-ms state))
        tid (:toast/id item)
        existed? (some #(= tid (:toast/id %)) (:toast/items state))
        base (vec (remove #(= tid (:toast/id %)) (:toast/items state)))
        appended (conj base item)
        max-n (:toast/max-toasts state)
        overflow (max 0 (- (count appended) max-n))
        dropped (subvec appended 0 overflow)
        kept (subvec appended overflow)
        cancel-fx (cond-> (mapv #(vector :fx/cancel-timer (:toast/id %))
                                dropped)
                    existed? (conj [:fx/cancel-timer tid]))]
    {:state (assoc state :toast/items kept)
     :effects (vec (concat cancel-fx (timer-fx item)))}))

(defn dismiss
  "Removes toast-id from queue and cancels its auto-dismiss timer."
  [state toast-id]
  (let [items (:toast/items state)
        kept (vec (remove #(= toast-id (:toast/id %)) items))
        removed? (< (count kept) (count items))]
    {:state (assoc state :toast/items kept)
     :effects (if removed? [[:fx/cancel-timer toast-id]] [])}))

(defn clear
  "Clears all queued toasts and cancels all pending timers."
  [state]
  (let [fx (mapv #(vector :fx/cancel-timer (:toast/id %))
                 (:toast/items state))]
    {:state (assoc state :toast/items [])
     :effects fx}))

(defn- update-toast
  [state toast-id f]
  (mapv #(if (= toast-id (:toast/id %)) (f %) %) (:toast/items state)))

(defn pause
  "Pauses auto-dismiss for toast-id and cancels its timer."
  [state toast-id]
  (let [items (:toast/items state)
        hit (some #(when (= toast-id (:toast/id %)) %) items)]
    (if (and hit (not (:toast/paused? hit)))
      {:state (assoc state :toast/items
                     (update-toast state toast-id
                                   #(assoc % :toast/paused? true)))
       :effects [[:fx/cancel-timer toast-id]]}
      {:state state :effects []})))

(defn resume
  "Resumes auto-dismiss for toast-id and reschedules its timer."
  [state toast-id]
  (let [items (:toast/items state)
        hit (some #(when (= toast-id (:toast/id %)) %) items)]
    (if (and hit (:toast/paused? hit))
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
  [state props]
  (let [cnt (count (:toast/items state))]
    (cond-> {:aria-label (or (:toast/aria-label props) "Notifications")
             :data-count (str cnt)
             :data-state (if (pos? cnt) "active" "empty")}
      (:toast/viewport-id props) (assoc :id (:toast/viewport-id props)))))

(defn build-item-attrs
  "Builds ARIA and data attributes for a single toast item."
  [item]
  (let [tone (normalize-tone (:toast/tone item))
        paused? (boolean (:toast/paused? item))]
    {:id (str "cc-toast-" (:toast/id item))
     :role (toast-role tone)
     :aria-live (toast-live tone)
     :aria-atomic "true"
     :data-tone (name tone)
     :data-state (if paused? "paused" "open")}))

(defn valid-state?
  "Validates a state map against ToastQueueState."
  [state]
  (m/validate ToastQueueState state))
