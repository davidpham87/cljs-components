(ns cljs-components.rf.toggle-group
  "Opt-in isolated Re-frame state slice for toggle-group instances."
  (:require [cljs-components.headless.toggle-group :as tg]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :toggle-group id])

(rf/reg-fx
 ::invoke-callback
 (fn [{:keys [callback value]}]
   (when (fn? callback)
     (callback value))))

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (tg/init-state
       (assoc props :toggle-group/id (or (:toggle-group/id props) (str id))))))

(defn- emit-value-fx
  [db id old-st nxt props]
  (let [changed? (not= (:toggle-group/value old-st) (:toggle-group/value nxt))
        val (:toggle-group/value nxt)
        f (:on-change props)
        ev (:rf/event props)]
    (cond-> {:db (assoc-in db (instance-path id) nxt)}
      (and changed? (fn? f))
      (assoc ::invoke-callback {:callback f :value val})
      (and changed? ev)
      (assoc :dispatch (conj ev val)))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path (ensure-state db id props))))))

(rf/reg-event-fx
 ::toggle
 (fn [{:keys [db]} [_ id opt-key norm-opts props]]
   (let [st (ensure-state db id props)
         nxt (tg/toggle-key st norm-opts opt-key)]
     (emit-value-fx db id st nxt props))))

(rf/reg-event-fx
 ::key-down
 (fn [{:keys [db]} [_ id key-name norm-opts props]]
   (let [st (ensure-state db id props)
         {:keys [state]} (tg/on-key-down st norm-opts key-name props)]
     (emit-value-fx db id st state props))))

(rf/reg-event-db
 ::reconcile
 (fn [db [_ id ext-val props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id)
               (tg/reconcile-external st ext-val)))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :toggle-group] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::value
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (:toggle-group/value st)))
