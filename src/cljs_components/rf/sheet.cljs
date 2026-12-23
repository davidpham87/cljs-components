(ns cljs-components.rf.sheet
  "Opt-in isolated Re-frame state slice for side/bottom drawer sheet."
  (:require [cljs-components.headless.sheet :as sheet]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :sheet id])

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (sheet/init-state (assoc props
                               :sheet/id (or (:sheet/id props) (str id))))))

(defn- emit-open-fx
  [db id next-st props]
  (let [ev (:rf/event props)]
    (cond-> {:db (assoc-in db (instance-path id) next-st)}
      ev (assoc :dispatch (conj ev (:sheet/open? next-st))))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path
                 (sheet/init-state (assoc props
                                          :sheet/id (or (:sheet/id props)
                                                        (str id)))))))))

(rf/reg-event-fx
 ::open
 (fn [{:keys [db]} [_ id props]]
   (let [st (ensure-state db id props)]
     (emit-open-fx db id (sheet/open-sheet st) props))))

(rf/reg-event-fx
 ::close
 (fn [{:keys [db]} [_ id return-value props]]
   (let [st (ensure-state db id props)]
     (emit-open-fx db id (sheet/close-sheet st return-value) props))))

(rf/reg-event-db
 ::reconcile
 (fn [db [_ id ext-open? props]]
   (assoc-in db (instance-path id)
             (sheet/reconcile-external (ensure-state db id props) ext-open?))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :sheet] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::open?
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (boolean (:sheet/open? st))))
