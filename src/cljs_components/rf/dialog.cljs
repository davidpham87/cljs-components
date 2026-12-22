(ns cljs-components.rf.dialog
  "Opt-in isolated Re-frame state slice for native <dialog> modals."
  (:require [cljs-components.headless.dialog :as dlg]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :dialog id])

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (dlg/init-state (assoc props
                             :dialog/id (or (:dialog/id props) (str id))))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path
                 (dlg/init-state (assoc props
                                        :dialog/id (or (:dialog/id props)
                                                       (str id)))))))))

(rf/reg-event-db
 ::open
 (fn [db [_ id props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (dlg/open-dialog st)))))

(rf/reg-event-db
 ::close
 (fn [db [_ id return-value props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (dlg/close-dialog st return-value)))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :dialog] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))
