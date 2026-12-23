(ns cljs-components.rf.menu
  "Opt-in isolated Re-frame state slice for dropdown menu components."
  (:require [cljs-components.headless.menu :as menu]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :dropdown-menu id])

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (menu/init-state (assoc props
                              :menu/id (or (:menu/id props) (str id))))))

(defn- emit-open-fx
  [db id next-st props]
  (let [ev (:rf/event props)]
    (cond-> {:db (assoc-in db (instance-path id) next-st)}
      ev (assoc :dispatch (conj ev (:menu/open? next-st))))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path
                 (menu/init-state (assoc props
                                         :menu/id (or (:menu/id props)
                                                      (str id)))))))))

(rf/reg-event-fx
 ::open
 (fn [{:keys [db]} [_ id items pos props]]
   (let [st (ensure-state db id props)]
     (emit-open-fx db id (menu/open-menu st items (or pos :first)) props))))

(rf/reg-event-fx
 ::close
 (fn [{:keys [db]} [_ id props]]
   (let [st (ensure-state db id props)]
     (emit-open-fx db id (menu/close-menu st) props))))

(rf/reg-event-fx
 ::toggle
 (fn [{:keys [db]} [_ id items props]]
   (let [st (ensure-state db id props)]
     (emit-open-fx db id (menu/toggle-menu st items) props))))

(rf/reg-event-db
 ::activate
 (fn [db [_ id items item-id props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (menu/activate-item st items item-id)))))

(rf/reg-event-fx
 ::select
 (fn [{:keys [db]} [_ id item props]]
   (let [st (ensure-state db id props)
         closed (menu/close-menu st)
         ev (:rf/event props)]
     (cond-> {:db (assoc-in db (instance-path id) closed)}
       (and ev item) (assoc :dispatch (conj ev (:item/id item)))))))

(rf/reg-event-fx
 ::key-down
 (fn [{:keys [db]} [_ id items key-name now-ms props]]
   (let [st (ensure-state db id props)
         res (menu/on-menu-key-down st items key-name (or now-ms 0))
         ev (:rf/event props)]
     (cond-> {:db (assoc-in db (instance-path id) (:state res))}
       (and ev (= :select (:action res)) (:item res))
       (assoc :dispatch (conj ev (:item/id (:item res))))))))

(rf/reg-event-db
 ::reconcile
 (fn [db [_ id items ext-open? props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id)
               (menu/reconcile-external st items ext-open?)))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :dropdown-menu] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::open?
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (boolean (:menu/open? st))))

(rf/reg-sub
 ::active-id
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (:menu/active-id st)))
