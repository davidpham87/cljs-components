(ns cljs-components.rf.card
  "Opt-in isolated Re-frame state slice for collapsible cards."
  (:require [cljs-components.headless.card :as card]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :card id])

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (card/init-state (assoc props
                              :card/id (or (:card/id props)
                                           (str id))))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path
                 (card/init-state (assoc props
                                         :card/id (or (:card/id props)
                                                      (str id)))))))))

(rf/reg-event-db
 ::toggle
 (fn [db [_ id props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (card/toggle st)))))

(rf/reg-event-db
 ::set-expanded
 (fn [db [_ id open? props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (card/set-expanded st open?)))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :card] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::expanded?
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _]
   (if (some? st) (boolean (:card/expanded? st)) true)))
