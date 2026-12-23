(ns cljs-components.rf.pagination
  "Opt-in isolated Re-frame state slice for pagination instances."
  (:require [cljs-components.headless.pagination :as pg]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :pagination id])

(rf/reg-fx
 ::invoke-callback
 (fn [{:keys [callback value]}]
   (when (fn? callback)
     (callback value))))

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (pg/init-state
       (assoc props :pagination/id (or (:pagination/id props) (str id))))))

(defn- emit-page-fx
  [db id nxt props]
  (let [p (:pagination/page nxt)
        f (:on-change props)
        ev (:rf/event props)]
    (cond-> {:db (assoc-in db (instance-path id) nxt)}
      (fn? f) (assoc ::invoke-callback {:callback f :value p})
      ev (assoc :dispatch (conj ev p)))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path (ensure-state db id props))))))

(rf/reg-event-fx
 ::go-to
 (fn [{:keys [db]} [_ id page props]]
   (let [st (ensure-state db id props)
         nxt (pg/go-to-page st page)]
     (emit-page-fx db id nxt props))))

(rf/reg-event-fx
 ::prev
 (fn [{:keys [db]} [_ id props]]
   (let [st (ensure-state db id props)
         nxt (pg/prev-page st)]
     (emit-page-fx db id nxt props))))

(rf/reg-event-fx
 ::next
 (fn [{:keys [db]} [_ id props]]
   (let [st (ensure-state db id props)
         nxt (pg/next-page st)]
     (emit-page-fx db id nxt props))))

(rf/reg-event-fx
 ::set-page-size
 (fn [{:keys [db]} [_ id page-size props]]
   (let [st (ensure-state db id props)
         nxt (pg/set-page-size st page-size)]
     (emit-page-fx db id nxt props))))

(rf/reg-event-db
 ::reconcile
 (fn [db [_ id props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (pg/reconcile-external st props)))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :pagination] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::page
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (:pagination/page st)))

(rf/reg-sub
 ::total-pages
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (:pagination/total-pages st)))
