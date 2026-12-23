(ns cljs-components.rf.accordion
  "Opt-in isolated Re-frame state slice for accordion instances."
  (:require [cljs-components.headless.accordion :as acc]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :accordion id])

(rf/reg-fx
 ::invoke-callback
 (fn [{:keys [callback value]}]
   (when (fn? callback)
     (callback value))))

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (acc/init-state
       (assoc props :accordion/id (or (:accordion/id props) (str id))))))

(defn- emit-expanded-fx
  [db id nxt props]
  (let [val (:accordion/expanded nxt)
        f (:on-change props)
        ev (:rf/event props)]
    (cond-> {:db (assoc-in db (instance-path id) nxt)}
      (fn? f) (assoc ::invoke-callback {:callback f :value val})
      ev (assoc :dispatch (conj ev val)))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path (ensure-state db id props))))))

(rf/reg-event-fx
 ::toggle
 (fn [{:keys [db]} [_ id item-id items props]]
   (let [st (ensure-state db id props)
         nxt (acc/toggle-item st items item-id)]
     (emit-expanded-fx db id nxt props))))

(rf/reg-event-db
 ::key-down
 (fn [db [_ id key-name items props]]
   (let [st (ensure-state db id props)
         {:keys [state]} (acc/on-key-down st items key-name)]
     (assoc-in db (instance-path id) state))))

(rf/reg-event-db
 ::reconcile
 (fn [db [_ id ext-expanded props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id)
               (acc/reconcile-external st ext-expanded)))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :accordion] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::expanded
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (:accordion/expanded st)))
