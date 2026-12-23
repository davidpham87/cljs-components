(ns cljs-components.rf.slider
  "Opt-in isolated Re-frame state slice for slider instances."
  (:require [cljs-components.headless.slider :as sl]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :slider id])

(rf/reg-fx
 ::invoke-callback
 (fn [{:keys [callback value]}]
   (when (fn? callback)
     (callback value))))

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (sl/init-state
       (assoc props :slider/id (or (:slider/id props) (str id))))))

(defn- emit-value-fx
  [db id nxt props]
  (let [val (:slider/value nxt)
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
 ::set-thumb
 (fn [{:keys [db]} [_ id idx raw-val props]]
   (let [st (ensure-state db id props)
         nxt (sl/set-thumb st idx raw-val)]
     (emit-value-fx db id nxt props))))

(rf/reg-event-fx
 ::key-down
 (fn [{:keys [db]} [_ id idx key-name props]]
   (let [st (ensure-state db id props)
         res (sl/on-key-down st idx key-name (:slider/large-step props))
         nxt (:state res)]
     (if (= (:slider/value st) (:slider/value nxt))
       {:db db}
       (emit-value-fx db id nxt props)))))

(rf/reg-event-db
 ::reconcile
 (fn [db [_ id ext-val props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id)
               (sl/reconcile-external st ext-val)))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :slider] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::value
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (:slider/value st)))
