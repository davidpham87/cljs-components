(ns cljs-components.rf.select
  "Opt-in isolated Re-frame state slice for the select component."
  (:require [cljs-components.headless.select :as sel]
            [cljs-components.rf.fx :as fx]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  (fx/instance-path :select id))

(rf/reg-fx ::invoke-callback fx/invoke-callback!)

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (sel/init-state (assoc props
                             :select/id (or (:select/id props)
                                            (str id))))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path
                 (sel/init-state (assoc props
                                        :select/id (or (:select/id props)
                                                       (str id)))))))))

(rf/reg-event-fx
 ::change
 (fn [{:keys [db]} [_ id raw options props]]
   (let [st (ensure-state db id props)
         next-st (sel/on-change st raw options)
         val (:select/value next-st)
         cb (:on-change props)
         ev (:rf/event props)]
     (cond-> {:db (assoc-in db (instance-path id) next-st)}
       (fn? cb) (assoc ::invoke-callback {:callback cb :value val})
       ev (assoc :dispatch (conj ev val))))))

(rf/reg-event-db
 ::reconcile
 (fn [db [_ id ext-val props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id)
               (sel/reconcile-external st ext-val)))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :select] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::value
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (:select/value st)))
