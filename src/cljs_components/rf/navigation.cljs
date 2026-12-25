(ns cljs-components.rf.navigation
  "Opt-in isolated Re-frame state slice for sidebar, top-bar, and drawer."
  (:require [cljs-components.headless.navigation :as nav]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :navigation id])

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (nav/init-state (assoc props
                             :nav/id (or (:nav/id props) (str id))))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path
                 (nav/init-state (assoc props
                                        :nav/id (or (:nav/id props)
                                                    (str id)))))))))

(rf/reg-event-db
 ::select
 (fn [db [_ id item-id props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (nav/select-item st item-id)))))

(rf/reg-event-db
 ::toggle-drawer
 (fn [db [_ id props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (nav/toggle-drawer st)))))

(rf/reg-event-db
 ::set-drawer-open
 (fn [db [_ id open? props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (nav/set-drawer-open st open?)))))

(rf/reg-event-db
 ::toggle-expanded
 (fn [db [_ id item-id props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (nav/toggle-expanded st item-id)))))

(rf/reg-event-db
 ::set-expanded
 (fn [db [_ id ids props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (nav/set-expanded st ids)))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :navigation] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::expanded
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (nav/expanded-ids st)))
