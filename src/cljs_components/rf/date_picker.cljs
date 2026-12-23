(ns cljs-components.rf.date-picker
  "Opt-in isolated Re-frame state slice for date picker."
  (:require [cljs-components.headless.date-picker :as dp]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :date-picker id])

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (dp/init-state (assoc props
                            :date-picker/id (or (:date-picker/id props)
                                                (str id))))))

(defn- emit-val-fx
  [db id next-st props]
  (let [ev (:rf/event props)
        val (:date-picker/value next-st)]
    (cond-> {:db (assoc-in db (instance-path id) next-st)}
      ev (assoc :dispatch (conj ev val)))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path
                 (dp/init-state
                  (assoc props
                         :date-picker/id (or (:date-picker/id props)
                                             (str id)))))))))

(rf/reg-event-db
 ::open
 (fn [db [_ id props]]
   (assoc-in db (instance-path id)
             (assoc (ensure-state db id props) :date-picker/open? true))))

(rf/reg-event-db
 ::close
 (fn [db [_ id props]]
   (assoc-in db (instance-path id)
             (assoc (ensure-state db id props) :date-picker/open? false))))

(rf/reg-event-db
 ::toggle
 (fn [db [_ id props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (update st :date-picker/open? not)))))

(rf/reg-event-db
 ::prev-month
 (fn [db [_ id props]]
   (assoc-in db (instance-path id)
             (dp/shift-month (ensure-state db id props) -1))))

(rf/reg-event-db
 ::next-month
 (fn [db [_ id props]]
   (assoc-in db (instance-path id)
             (dp/shift-month (ensure-state db id props) 1))))

(rf/reg-event-fx
 ::select
 (fn [{:keys [db]} [_ id iso props]]
   (let [st (ensure-state db id props)
         nxt (dp/select-date st iso props)]
     (emit-val-fx db id nxt props))))

(rf/reg-event-fx
 ::key-down
 (fn [{:keys [db]} [_ id key-evt props]]
   (let [st (ensure-state db id props)
         res (dp/on-grid-key-down st key-evt props)]
     (if (:selected? res)
       (emit-val-fx db id (:state res) props)
       {:db (assoc-in db (instance-path id) (:state res))}))))

(rf/reg-event-fx
 ::clear
 (fn [{:keys [db]} [_ id props]]
   (let [st (assoc (ensure-state db id props) :date-picker/value nil)]
     (emit-val-fx db id st props))))

(rf/reg-event-db
 ::reconcile
 (fn [db [_ id ext-val props]]
   (assoc-in db (instance-path id)
             (dp/reconcile-external (ensure-state db id props) ext-val))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :date-picker] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::value
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (:date-picker/value st)))

(rf/reg-sub
 ::open?
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (boolean (:date-picker/open? st))))
