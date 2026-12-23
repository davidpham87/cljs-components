(ns cljs-components.rf.popover
  "Opt-in isolated Re-frame state slice for popover components."
  (:require [cljs-components.headless.popover :as pop]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :popover id])

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (pop/init-state (assoc props
                             :popover/id (or (:popover/id props)
                                             (str id))))))

(defn- emit-open-fx
  [db id next-st props]
  (let [ev (:rf/event props)
        open? (:popover/open? next-st)]
    (cond-> {:db (assoc-in db (instance-path id) next-st)}
      ev (assoc :dispatch (conj ev open?)))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path
                 (pop/init-state (assoc props
                                        :popover/id (or (:popover/id props)
                                                        (str id)))))))))

(rf/reg-event-fx
 ::open
 (fn [{:keys [db]} [_ id props]]
   (let [st (ensure-state db id props)]
     (emit-open-fx db id (pop/open-popover st) props))))

(rf/reg-event-fx
 ::close
 (fn [{:keys [db]} [_ id props]]
   (let [st (ensure-state db id props)]
     (emit-open-fx db id (pop/close-popover st) props))))

(rf/reg-event-fx
 ::toggle
 (fn [{:keys [db]} [_ id props]]
   (let [st (ensure-state db id props)]
     (emit-open-fx db id (pop/toggle-popover st) props))))

(rf/reg-event-db
 ::reconcile
 (fn [db [_ id ext-open? props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id)
               (pop/reconcile-external st ext-open?)))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :popover] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::open?
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (boolean (:popover/open? st))))
