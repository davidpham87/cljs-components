(ns cljs-components.rf.stepper
  "Opt-in isolated Re-frame state slice for stepper."
  (:require [cljs-components.headless.stepper :as stp]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :stepper id])

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (stp/init-state (assoc props
                             :stepper/id (or (:stepper/id props) (str id))))))

(defn- emit-idx-fx
  [db id next-st props]
  (let [ev (:rf/event props)]
    (cond-> {:db (assoc-in db (instance-path id) next-st)}
      ev (assoc :dispatch (conj ev (:stepper/current-idx next-st))))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path
                 (stp/init-state (assoc props
                                        :stepper/id (or (:stepper/id props)
                                                        (str id)))))))))

(rf/reg-event-fx
 ::go-to
 (fn [{:keys [db]} [_ id steps idx props]]
   (let [st (ensure-state db id props)]
     (emit-idx-fx db id (stp/go-to st steps idx) props))))

(rf/reg-event-fx
 ::next
 (fn [{:keys [db]} [_ id steps props]]
   (let [st (ensure-state db id props)]
     (emit-idx-fx db id (stp/go-next st steps) props))))

(rf/reg-event-fx
 ::prev
 (fn [{:keys [db]} [_ id steps props]]
   (let [st (ensure-state db id props)]
     (emit-idx-fx db id (stp/go-prev st steps) props))))

(rf/reg-event-db
 ::mark-completed
 (fn [db [_ id step-id props]]
   (assoc-in db (instance-path id)
             (stp/mark-completed (ensure-state db id props) step-id))))

(rf/reg-event-db
 ::mark-error
 (fn [db [_ id step-id err? props]]
   (assoc-in db (instance-path id)
             (stp/mark-error (ensure-state db id props) step-id err?))))

(rf/reg-event-db
 ::reconcile
 (fn [db [_ id steps ext-idx props]]
   (assoc-in db (instance-path id)
             (stp/reconcile-external (ensure-state db id props)
                                     steps ext-idx))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :stepper] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::current-idx
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (or (:stepper/current-idx st) 0)))
