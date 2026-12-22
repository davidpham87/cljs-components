(ns cljs-components.rf.controls
  "Opt-in isolated Re-frame state slice for data-driven controls-panel."
  (:require [cljs-components.headless.controls :as ctrl]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :controls id])

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (ctrl/init-state (assoc props
                              :controls/id (or (:controls/id props)
                                               (str id))))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path
                 (ctrl/init-state (assoc props
                                         :controls/id (or (:controls/id props)
                                                          (str id)))))))))

(rf/reg-event-db
 ::set-param
 (fn [db [_ id k v props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (ctrl/set-param st k v)))))

(rf/reg-event-db
 ::reset
 (fn [db [_ id props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (ctrl/reset-params st)))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :controls] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))
