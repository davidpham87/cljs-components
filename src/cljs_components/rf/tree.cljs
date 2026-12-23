(ns cljs-components.rf.tree
  "Opt-in isolated Re-frame state slice for tree view."
  (:require [cljs-components.headless.tree :as tree]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :tree-view id])

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (tree/init-state (assoc props
                              :tree/id (or (:tree/id props) (str id))))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path
                 (tree/init-state (assoc props
                                         :tree/id (or (:tree/id props)
                                                      (str id)))))))))

(rf/reg-event-db
 ::toggle-expand
 (fn [db [_ id node-id props]]
   (assoc-in db (instance-path id)
             (tree/toggle-expand (ensure-state db id props) node-id))))

(rf/reg-event-db
 ::expand
 (fn [db [_ id node-id props]]
   (assoc-in db (instance-path id)
             (tree/expand-node (ensure-state db id props) node-id))))

(rf/reg-event-db
 ::collapse
 (fn [db [_ id node-id props]]
   (assoc-in db (instance-path id)
             (tree/collapse-node (ensure-state db id props) node-id))))

(rf/reg-event-db
 ::activate
 (fn [db [_ id node-id props]]
   (assoc-in db (instance-path id)
             (assoc (ensure-state db id props) :tree/active-id node-id))))

(rf/reg-event-fx
 ::select
 (fn [{:keys [db]} [_ id nodes node-id props]]
   (let [st (ensure-state db id props)
         nxt (tree/select-node st nodes node-id)
         ev (:rf/event props)]
     (cond-> {:db (assoc-in db (instance-path id) nxt)}
       ev (assoc :dispatch (conj ev (:tree/selected nxt)))))))

(rf/reg-event-fx
 ::key-down
 (fn [{:keys [db]} [_ id nodes key-name props]]
   (let [st (ensure-state db id props)
         res (tree/on-key-down st nodes key-name)
         nxt (:state res)
         ev (:rf/event props)]
     (cond-> {:db (assoc-in db (instance-path id) nxt)}
       (and ev (:selected-id res))
       (assoc :dispatch (conj ev (:tree/selected nxt)))))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :tree-view] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::expanded
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (or (:tree/expanded st) #{})))

(rf/reg-sub
 ::selected
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (or (:tree/selected st) #{})))

(rf/reg-sub
 ::active-id
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (:tree/active-id st)))
