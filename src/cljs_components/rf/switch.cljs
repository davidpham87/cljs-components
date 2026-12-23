(ns cljs-components.rf.switch
  "Opt-in isolated Re-frame state slice for switch instances."
  (:require [cljs-components.headless.switch :as sw]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :switch id])

(rf/reg-fx
 ::invoke-callback
 (fn [{:keys [callback value]}]
   (when (fn? callback)
     (callback value))))

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (sw/init-state (assoc props
                            :switch/id (or (:switch/id props) (str id))))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path (ensure-state db id props))))))

(rf/reg-event-fx
 ::toggle
 (fn [{:keys [db]} [_ id props]]
   (let [st (ensure-state db id props)
         nxt (sw/toggle st (boolean (:switch/disabled? props)))
         val (:switch/checked? nxt)
         f (:on-change props)
         ev (:rf/event props)]
     (cond-> {:db (assoc-in db (instance-path id) nxt)}
       (fn? f) (assoc ::invoke-callback {:callback f :value val})
       ev (assoc :dispatch (conj ev val))))))

(rf/reg-event-fx
 ::set-checked
 (fn [{:keys [db]} [_ id checked? props]]
   (let [st (ensure-state db id props)
         nxt (sw/set-checked st checked?)
         val (:switch/checked? nxt)
         f (:on-change props)
         ev (:rf/event props)]
     (cond-> {:db (assoc-in db (instance-path id) nxt)}
       (fn? f) (assoc ::invoke-callback {:callback f :value val})
       ev (assoc :dispatch (conj ev val))))))

(rf/reg-event-db
 ::reconcile
 (fn [db [_ id ext-checked? props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id)
               (sw/reconcile-external st ext-checked?)))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :switch] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::checked?
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (boolean (:switch/checked? st))))
