(ns cljs-components.rf.split-view
  "Opt-in isolated Re-frame state slice for split-view instances."
  (:require [cljs-components.headless.split-view :as sv]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :split-view id])

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (sv/init-state (assoc props
                            :split/id (or (:split/id props) (str id))))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path
                 (sv/init-state (assoc props
                                       :split/id (or (:split/id props)
                                                     (str id)))))))))

(rf/reg-event-db
 ::set-mobile-tab
 (fn [db [_ id side props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (sv/set-mobile-tab st side)))))

(rf/reg-event-db
 ::set-desktop-mode
 (fn [db [_ id mode props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (sv/set-desktop-mode st mode)))))

(rf/reg-event-db
 ::set-pct
 (fn [db [_ id pct props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (sv/set-pct st pct)))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :split-view] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))
