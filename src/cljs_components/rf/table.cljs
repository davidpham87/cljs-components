(ns cljs-components.rf.table
  "Opt-in isolated Re-frame state slice for sortable tables."
  (:require [cljs-components.headless.table :as tbl]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :table id])

(defn- ensure-sort
  [db id props]
  (or (get-in db (instance-path id))
      (tbl/init-sort props)))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path (tbl/init-sort props))))))

(rf/reg-event-db
 ::toggle-sort
 (fn [db [_ id col-key props]]
   (let [st (ensure-sort db id props)]
     (assoc-in db (instance-path id) (tbl/toggle-sort st col-key)))))

(rf/reg-event-db
 ::reset-sort
 (fn [db [_ id props]]
   (assoc-in db (instance-path id) (tbl/init-sort props))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :table] dissoc id)))

(rf/reg-sub
 ::sort-state
 (fn [db [_ id]]
   (get-in db (instance-path id))))
