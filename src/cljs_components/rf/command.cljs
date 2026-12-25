(ns cljs-components.rf.command
  "Opt-in isolated Re-frame state slice for command palette."
  (:require [cljs-components.headless.command :as cmd]
            [cljs-components.rf.fx :as fx]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  (fx/instance-path :command-palette id))

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (cmd/init-state (assoc props
                             :command/id (or (:command/id props)
                                             (str id))))))

;; Keeps 2-arg (callback item-id item) contract distinct from 1-arg fx.
(rf/reg-fx
 ::invoke-callback
 (fn [{:keys [callback item-id item]}]
   (when (fn? callback)
     (callback item-id item))))

(defn- emit-select-fx
  [db id props {:keys [state effects]}]
  (let [base {:db (assoc-in db (instance-path id) state)}
        cb (:on-select props)
        ev (:rf/event props)]
    (reduce (fn [fx [kind item-id item]]
              (if (= :fx/emit-select kind)
                (cond-> fx
                  (fn? cb) (assoc ::invoke-callback
                                  {:callback cb :item-id item-id :item item})
                  ev (assoc :dispatch (conj ev item-id)))
                fx))
            base
            effects)))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path
                 (cmd/init-state (assoc props
                                        :command/id (or (:command/id props)
                                                        (str id)))))))))

(rf/reg-event-db
 ::open
 (fn [db [_ id items props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (cmd/open-palette st items)))))

(rf/reg-event-db
 ::close
 (fn [db [_ id props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (cmd/close-palette st)))))

(rf/reg-event-db
 ::toggle
 (fn [db [_ id items props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (cmd/toggle-palette st items)))))

(rf/reg-event-db
 ::set-query
 (fn [db [_ id query items props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (cmd/set-query st query items)))))

(rf/reg-event-fx
 ::select
 (fn [{:keys [db]} [_ id item props]]
   (let [st (ensure-state db id props)]
     (emit-select-fx db id props (cmd/select-item st item)))))

(rf/reg-event-fx
 ::key-down
 (fn [{:keys [db]} [_ id key-name items props]]
   (let [st (ensure-state db id props)
         res (cmd/on-key-down st key-name items)]
     (emit-select-fx db id props res))))

(rf/reg-event-db
 ::reconcile
 (fn [db [_ id ext-open? items props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id)
               (cmd/reconcile-external st ext-open? items)))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :command-palette] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::open?
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (boolean (:command/open? st))))

(rf/reg-sub
 ::query
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (or (:command/query st) "")))

(rf/reg-sub
 ::active-id
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (:command/active-id st)))

(rf/reg-sub
 ::recent-ids
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (or (:command/recent-ids st) [])))
