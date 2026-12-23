(ns cljs-components.rf.checkbox
  "Opt-in isolated Re-frame state slices for checkbox and checkbox-group."
  (:require [cljs-components.headless.checkbox :as cb]
            [re-frame.core :as rf]))

(defn- cb-path
  [id]
  [:cljs-components/state :checkbox id])

(defn- group-path
  [id]
  [:cljs-components/state :checkbox-group id])

(rf/reg-fx
 ::invoke-callback
 (fn [{:keys [callback value]}]
   (when (fn? callback)
     (callback value))))

(defn- ensure-cb-state
  [db id props]
  (or (get-in db (cb-path id))
      (cb/init-state (assoc props
                            :checkbox/id (or (:checkbox/id props)
                                             (str id))))))

(defn- ensure-group-state
  [db id props]
  (or (get-in db (group-path id))
      (cb/init-group-state
       (assoc props :checkbox-group/id (or (:checkbox-group/id props)
                                           (str id))))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (cb-path id)]
     (if (get-in db path)
       db
       (assoc-in db path (ensure-cb-state db id props))))))

(rf/reg-event-fx
 ::toggle
 (fn [{:keys [db]} [_ id props]]
   (let [st (ensure-cb-state db id props)
         nxt (cb/toggle st (boolean (:checkbox/disabled? props)))
         val (:checkbox/checked? nxt)
         f (:on-change props)
         ev (:rf/event props)]
     (cond-> {:db (assoc-in db (cb-path id) nxt)}
       (fn? f) (assoc ::invoke-callback {:callback f :value val})
       ev (assoc :dispatch (conj ev val))))))

(rf/reg-event-fx
 ::set-checked
 (fn [{:keys [db]} [_ id checked? props]]
   (let [st (ensure-cb-state db id props)
         nxt (cb/set-checked st checked?)
         val (:checkbox/checked? nxt)
         f (:on-change props)
         ev (:rf/event props)]
     (cond-> {:db (assoc-in db (cb-path id) nxt)}
       (fn? f) (assoc ::invoke-callback {:callback f :value val})
       ev (assoc :dispatch (conj ev val))))))

(rf/reg-event-db
 ::reconcile
 (fn [db [_ id ext-checked? ext-indet? props]]
   (let [st (ensure-cb-state db id props)]
     (assoc-in db (cb-path id)
               (cb/reconcile-external st ext-checked? ext-indet?)))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :checkbox] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (cb-path id))))

(rf/reg-sub
 ::checked?
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (boolean (:checkbox/checked? st))))

(rf/reg-event-db
 ::init-group
 (fn [db [_ id props]]
   (let [path (group-path id)]
     (if (get-in db path)
       db
       (assoc-in db path (ensure-group-state db id props))))))

(rf/reg-event-fx
 ::toggle-group-value
 (fn [{:keys [db]} [_ id item-val props]]
   (let [st (ensure-group-state db id props)
         nxt (cb/toggle-group-value st item-val)
         vals-out (:checkbox-group/values nxt)
         f (:on-change props)
         ev (:rf/event props)]
     (cond-> {:db (assoc-in db (group-path id) nxt)}
       (fn? f) (assoc ::invoke-callback {:callback f :value vals-out})
       ev (assoc :dispatch (conj ev vals-out))))))

(rf/reg-event-db
 ::reconcile-group
 (fn [db [_ id ext-values props]]
   (let [st (ensure-group-state db id props)]
     (assoc-in db (group-path id)
               (cb/reconcile-group-external st ext-values)))))

(rf/reg-event-db
 ::dispose-group
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :checkbox-group] dissoc id)))

(rf/reg-sub
 ::group-state
 (fn [db [_ id]]
   (get-in db (group-path id))))

(rf/reg-sub
 ::group-values
 (fn [[_ id]] (rf/subscribe [::group-state id]))
 (fn [st _] (vec (:checkbox-group/values st))))
