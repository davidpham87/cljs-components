(ns cljs-components.rf.radio-group
  "Opt-in isolated Re-frame state slice for radio-group instances."
  (:require [cljs-components.headless.radio-group :as rg]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :radio-group id])

(rf/reg-fx
 ::invoke-callback
 (fn [{:keys [callback value]}]
   (when (fn? callback)
     (callback value))))

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (rg/init-state
       (assoc props :radio-group/id (or (:radio-group/id props) (str id))))))

(defn- emit-value-fx
  [db id nxt props]
  (let [val (:radio-group/value nxt)
        f (:on-change props)
        ev (:rf/event props)]
    (cond-> {:db (assoc-in db (instance-path id) nxt)}
      (fn? f) (assoc ::invoke-callback {:callback f :value val})
      ev (assoc :dispatch (conj ev val)))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path (ensure-state db id props))))))

(rf/reg-event-fx
 ::select
 (fn [{:keys [db]} [_ id opt-key norm-opts props]]
   (let [st (ensure-state db id props)
         nxt (rg/select-key st norm-opts opt-key)]
     (emit-value-fx db id nxt props))))

(rf/reg-event-fx
 ::key-down
 (fn [{:keys [db]} [_ id key-name norm-opts props]]
   (let [st (ensure-state db id props)
         res (rg/on-key-down st norm-opts key-name)
         nxt (:state res)]
     (if (= (:radio-group/selected-key st) (:radio-group/selected-key nxt))
       {:db (assoc-in db (instance-path id) nxt)}
       (emit-value-fx db id nxt props)))))

(rf/reg-event-db
 ::reconcile
 (fn [db [_ id ext-val norm-opts props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id)
               (rg/reconcile-external st norm-opts ext-val)))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :radio-group] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::value
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (:radio-group/value st)))
