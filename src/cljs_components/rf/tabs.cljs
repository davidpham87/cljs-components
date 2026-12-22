(ns cljs-components.rf.tabs
  "Opt-in isolated Re-frame state slice for WAI-ARIA tabs instances."
  (:require [cljs-components.headless.tabs :as tabs]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :tabs id])

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (tabs/init-state (assoc props
                              :tabs/id (or (:tabs/id props) (str id))))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path
                 (tabs/init-state (assoc props
                                         :tabs/id (or (:tabs/id props)
                                                      (str id)))))))))

(rf/reg-event-db
 ::select
 (fn [db [_ id tab-id items props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (tabs/select-tab st items tab-id)))))

(rf/reg-event-db
 ::reconcile
 (fn [db [_ id ext-id items props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id)
               (tabs/reconcile-external st items ext-id)))))

(rf/reg-event-db
 ::key-down
 (fn [db [_ id key-name orientation items props]]
   (let [st (ensure-state db id props)
         {:keys [state]} (tabs/on-key-down st items key-name orientation)]
     (assoc-in db (instance-path id) state))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :tabs] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))
