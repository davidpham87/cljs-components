(ns cljs-components.rf.combobox
  "Opt-in isolated Re-frame state slice for combobox components."
  (:require [cljs-components.headless.combobox :as cb]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :combobox id])

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (cb/init-state (assoc props
                            :combobox/id (or (:combobox/id props)
                                             (str id))))))

(rf/reg-fx
 ::invoke-callback
 (fn [{:keys [callback value]}]
   (when (fn? callback)
     (callback value))))

(rf/reg-fx
 ::focus-input
 (fn [dom-id]
   (when (and dom-id (exists? js/document))
     (when-let [el (.getElementById js/document dom-id)]
       (when (fn? (.-focus el))
         (.focus el))))))

(rf/reg-fx
 ::prevent-default
 (fn [dom-evt]
   (when (and dom-evt (fn? (.-preventDefault dom-evt)))
     (.preventDefault dom-evt))))

(defn- apply-effects
  [db id props {:keys [state effects]}]
  (let [base {:db (assoc-in db (instance-path id) state)}
        cb-fn (:on-select props)
        ev (:rf/event props)]
    (reduce (fn [fx [kind a]]
              (case kind
                :fx/emit-select
                (cond-> fx
                  (fn? cb-fn) (assoc ::invoke-callback
                                     {:callback cb-fn :value a})
                  ev (assoc :dispatch (conj ev a)))
                :fx/focus-input (assoc fx ::focus-input a)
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
                 (cb/init-state (assoc props
                                       :combobox/id (or (:combobox/id props)
                                                        (str id)))))))))

(rf/reg-event-fx
 ::change
 (fn [{:keys [db]} [_ id raw options props]]
   (let [st (ensure-state db id props)]
     (apply-effects db id props (cb/on-input-change st raw options props)))))

(rf/reg-event-db
 ::composition-start
 (fn [db [_ id props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (cb/on-composition-start st)))))

(rf/reg-event-fx
 ::composition-end
 (fn [{:keys [db]} [_ id raw options props]]
   (let [st (ensure-state db id props)]
     (apply-effects db id props
                    (cb/on-composition-end st raw options props)))))

(rf/reg-event-db
 ::focus
 (fn [db [_ id options props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (cb/on-focus st options props)))))

(rf/reg-event-fx
 ::blur
 (fn [{:keys [db]} [_ id options props]]
   (let [st (ensure-state db id props)]
     (apply-effects db id props (cb/on-blur st options props)))))

(rf/reg-event-fx
 ::key-down
 (fn [{:keys [db]} [_ id key-evt options props dom-evt]]
   (let [st (ensure-state db id props)
         res (cb/on-key-down st key-evt options props)
         fx (apply-effects db id props res)]
     (cond-> fx
       (and dom-evt (:prevent-default? res))
       (assoc ::prevent-default dom-evt)))))

(rf/reg-event-fx
 ::select
 (fn [{:keys [db]} [_ id opt props]]
   (let [st (ensure-state db id props)]
     (apply-effects db id props (cb/select-option st opt)))))

(rf/reg-event-db
 ::open
 (fn [db [_ id options props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id)
               (cb/open-listbox st options :first
                                (:combobox/filter-fn props))))))

(rf/reg-event-db
 ::close
 (fn [db [_ id props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (cb/close-listbox st)))))

(rf/reg-event-db
 ::toggle
 (fn [db [_ id options props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id)
               (if (:combobox/open? st)
                 (cb/close-listbox st)
                 (cb/open-listbox st options :first
                                  (:combobox/filter-fn props)))))))

(rf/reg-event-fx
 ::clear
 (fn [{:keys [db]} [_ id props]]
   (let [st (ensure-state db id props)]
     (apply-effects db id props (cb/clear st)))))

(rf/reg-event-db
 ::reconcile
 (fn [db [_ id ext-val options props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id)
               (cb/reconcile-external st ext-val options)))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :combobox] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::value
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (:combobox/selected-value st)))

(rf/reg-sub
 ::draft
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (:input/draft st "")))

(rf/reg-sub
 ::open?
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (boolean (:combobox/open? st))))
