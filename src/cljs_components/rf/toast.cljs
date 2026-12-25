(ns cljs-components.rf.toast
  "Opt-in isolated Re-frame toast queue with reg-fx timer scheduling."
  (:require [cljs-components.headless.toast :as toast]
            [cljs-components.rf.fx :as fx]
            [re-frame.core :as rf]))

(defonce ^:private toast-timers (atom {}))

(defn- instance-path
  [id]
  (fx/instance-path :toast id))

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (toast/init-state (or props {}))))

(defn- cancel-timer!
  [timer-key]
  (when-let [handle (get @toast-timers timer-key)]
    (js/clearTimeout handle)
    (swap! toast-timers dissoc timer-key)))

(rf/reg-fx
 ::schedule-timer
 (fn [entries]
   (doseq [{:keys [viewport-id toast-id ms]} (if (map? entries)
                                               [entries]
                                               entries)]
     (let [tkey [viewport-id toast-id]]
       (cancel-timer! tkey)
       (let [h (js/setTimeout
                (fn []
                  (swap! toast-timers dissoc tkey)
                  (rf/dispatch [::dismiss viewport-id toast-id]))
                ms)]
         (swap! toast-timers assoc tkey h))))))

(rf/reg-fx
 ::cancel-timer
 (fn [keys-seq]
   (doseq [tkey (if (and (vector? keys-seq) (= 2 (count keys-seq))
                         (not (vector? (first keys-seq))))
                  [keys-seq]
                  keys-seq)]
     (cancel-timer! tkey))))

(rf/reg-fx
 ::invoke-callback
 (fn [{:keys [callback toast-id]}]
   (fx/invoke-callback! {:callback callback :value toast-id})))

(defn- apply-effects
  [db id {:keys [state effects]}]
  (let [sched (keep (fn [[k a b]]
                      (when (= :fx/schedule-timer k)
                        {:viewport-id id :toast-id a :ms b}))
                    effects)
        cancels (keep (fn [[k a]]
                        (when (= :fx/cancel-timer k) [id a]))
                      effects)]
    (cond-> {:db (assoc-in db (instance-path id) state)}
      (seq cancels) (assoc ::cancel-timer (vec cancels))
      (seq sched) (assoc ::schedule-timer (vec sched)))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path (toast/init-state (or props {})))))))

(rf/reg-event-fx
 ::push
 (fn [{:keys [db]} [_ id toast-spec]]
   (let [st (ensure-state db id nil)]
     (apply-effects db id (toast/enqueue st toast-spec)))))

(rf/reg-event-fx
 ::dismiss
 (fn [{:keys [db]} [_ id toast-id]]
   (let [st (ensure-state db id nil)]
     (apply-effects db id (toast/dismiss st toast-id)))))

(rf/reg-event-fx
 ::clear
 (fn [{:keys [db]} [_ id]]
   (let [st (ensure-state db id nil)]
     (apply-effects db id (toast/clear st)))))

(rf/reg-event-fx
 ::pause
 (fn [{:keys [db]} [_ id toast-id]]
   (let [st (ensure-state db id nil)]
     (apply-effects db id (toast/pause st toast-id)))))

(rf/reg-event-fx
 ::resume
 (fn [{:keys [db]} [_ id toast-id]]
   (let [st (ensure-state db id nil)]
     (apply-effects db id (toast/resume st toast-id)))))

(rf/reg-event-fx
 ::dispose
 (fn [{:keys [db]} [_ id]]
   (let [st (get-in db (instance-path id))
         cancels (mapv #(vector id (:toast/id %)) (:toast/items st))]
     (cond-> {:db (update-in db [:cljs-components/state :toast] dissoc id)}
       (seq cancels) (assoc ::cancel-timer cancels)))))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::items
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (or (:toast/items st) [])))
