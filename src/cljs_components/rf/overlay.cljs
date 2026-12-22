(ns cljs-components.rf.overlay
  "Opt-in isolated Re-frame state slice for fullscreen-overlay."
  (:require [cljs-components.headless.overlay :as ov]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :overlay id])

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (ov/init-state (assoc props
                            :overlay/id (or (:overlay/id props)
                                            (str id))))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path
                 (ov/init-state (assoc props
                                       :overlay/id (or (:overlay/id props)
                                                       (str id)))))))))

(rf/reg-event-db
 ::set-stage-mode
 (fn [db [_ id mode props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (ov/set-stage-mode st mode)))))

(rf/reg-event-db
 ::toggle-controls
 (fn [db [_ id props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (ov/toggle-controls st)))))

(rf/reg-event-db
 ::toggle-paused
 (fn [db [_ id props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (ov/toggle-paused st)))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :overlay] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))
