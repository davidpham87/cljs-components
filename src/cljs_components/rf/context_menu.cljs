(ns cljs-components.rf.context-menu
  "Opt-in isolated Re-frame state slice for context menu."
  (:require [cljs-components.headless.context-menu :as cm]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :context-menu id])

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (cm/init-state (assoc props
                            :context-menu/id (or (:context-menu/id props)
                                                 (str id))))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path
                 (cm/init-state
                  (assoc props
                         :context-menu/id (or (:context-menu/id props)
                                              (str id)))))))))

(rf/reg-event-db
 ::open-at
 (fn [db [_ id items x y bounds props]]
   (assoc-in db (instance-path id)
             (cm/open-at (ensure-state db id props) items x y (or bounds {})))))

(rf/reg-event-db
 ::close
 (fn [db [_ id props]]
   (assoc-in db (instance-path id)
             (cm/close-menu (ensure-state db id props)))))

(rf/reg-event-db
 ::activate
 (fn [db [_ id items item-id props]]
   (assoc-in db (instance-path id)
             (cm/activate-item (ensure-state db id props) items item-id))))

(rf/reg-event-fx
 ::select
 (fn [{:keys [db]} [_ id item props]]
   (let [st (ensure-state db id props)
         ev (:rf/event props)]
     (cond-> {:db (assoc-in db (instance-path id) (cm/close-menu st))}
       (and ev item) (assoc :dispatch (conj ev (:item/id item)))))))

(rf/reg-event-fx
 ::key-down
 (fn [{:keys [db]} [_ id items key-name now-ms props]]
   (let [st (ensure-state db id props)
         res (cm/on-menu-key-down st items key-name (or now-ms 0))
         ev (:rf/event props)]
     (cond-> {:db (assoc-in db (instance-path id) (:state res))}
       (and ev (= :select (:action res)) (:item res))
       (assoc :dispatch (conj ev (:item/id (:item res))))))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :context-menu] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::open?
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (boolean (:menu/open? st))))

(rf/reg-sub
 ::position
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] {:x (or (:context-menu/x st) 0)
             :y (or (:context-menu/y st) 0)}))
