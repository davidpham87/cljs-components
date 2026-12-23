(ns cljs-components.rf.text-input
  "Opt-in isolated Re-frame state slice and FX for the text input family."
  (:require [cljs-components.headless.text-input :as ti]
            [re-frame.core :as rf]))

(defonce ^:private debounce-timers (atom {}))

(defn- instance-path
  [id]
  [:cljs-components/state :text-input id])

(defn- cancel-timer!
  [id]
  (when-let [handle (get @debounce-timers id)]
    (js/clearTimeout handle)
    (swap! debounce-timers dissoc id)))

(rf/reg-fx
 ::schedule-debounce
 (fn [{:keys [id ms value on-commit rf-event]}]
   (cancel-timer! id)
   (let [handle (js/setTimeout
                 (fn []
                   (swap! debounce-timers dissoc id)
                   (rf/dispatch [::commit-debounced id value
                                 on-commit rf-event]))
                 ms)]
     (swap! debounce-timers assoc id handle))))

(rf/reg-fx ::cancel-debounce cancel-timer!)

(rf/reg-fx
 ::focus-input
 (fn [dom-id]
   (when (and dom-id (exists? js/document))
     (when-let [el (.getElementById js/document dom-id)]
       (.focus el)))))

(rf/reg-fx
 ::invoke-callback
 (fn [{:keys [callback value]}]
   (when (fn? callback)
     (callback value))))

(defn- emit-commit-fx
  [fx-map val props]
  (let [cb (:on-commit props)
        ev (:rf/event props)]
    (cond-> fx-map
      (fn? cb) (assoc ::invoke-callback {:callback cb :value val})
      ev (assoc :dispatch (conj ev val)))))

(defn- apply-effect
  [id props fx-map [kind a b]]
  (case kind
    :fx/emit-commit (emit-commit-fx fx-map a props)
    :fx/schedule-debounce (assoc fx-map ::schedule-debounce
                                 {:id id :ms a :value b
                                  :on-commit (:on-commit props)
                                  :rf-event (:rf/event props)})
    :fx/cancel-debounce (assoc fx-map ::cancel-debounce id)
    :fx/focus-input (assoc fx-map ::focus-input a)
    fx-map))

(defn- effects->rf-map
  [db id props {:keys [state effects]}]
  (let [base {:db (assoc-in db (instance-path id) state)}]
    (reduce #(apply-effect id props %1 %2) base effects)))

(defn- dom-id-for
  [id]
  (cond
    (keyword? id) (if-let [ns-part (namespace id)]
                    (str ns-part "-" (name id))
                    (name id))
    (string? id) id
    :else (str id)))

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (ti/init-state (assoc props
                            :input/id (or (:input/id props)
                                          (dom-id-for id))))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path
                 (ti/init-state (assoc props
                                       :input/id (or (:input/id props)
                                                     (dom-id-for id)))))))))

(rf/reg-event-fx
 ::change
 (fn [{:keys [db]} [_ id raw props]]
   (let [st (ensure-state db id props)]
     (effects->rf-map db id props (ti/on-change st raw props)))))

(rf/reg-event-db
 ::composition-start
 (fn [db [_ id props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (ti/on-composition-start st)))))

(rf/reg-event-fx
 ::composition-end
 (fn [{:keys [db]} [_ id raw props]]
   (let [st (ensure-state db id props)]
     (effects->rf-map db id props (ti/on-composition-end st raw props)))))

(rf/reg-event-db
 ::focus
 (fn [db [_ id props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (ti/on-focus st)))))

(rf/reg-event-fx
 ::blur
 (fn [{:keys [db]} [_ id props]]
   (let [st (ensure-state db id props)]
     (effects->rf-map db id props (ti/on-blur st props)))))

(rf/reg-event-fx
 ::key-down
 (fn [{:keys [db]} [_ id key-evt props]]
   (let [st (ensure-state db id props)]
     (effects->rf-map db id props (ti/on-key-down st key-evt props)))))

(rf/reg-event-fx
 ::clear
 (fn [{:keys [db]} [_ id props]]
   (let [st (ensure-state db id props)]
     (effects->rf-map db id props (ti/clear st props)))))

(rf/reg-event-db
 ::toggle-password
 (fn [db [_ id props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (ti/toggle-password st)))))

(rf/reg-event-db
 ::reconcile
 (fn [db [_ id ext-val props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id)
               (ti/reconcile-external st ext-val props)))))

(rf/reg-event-db
 ::reset
 (fn [db [_ id value props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (ti/reset st value props)))))

(rf/reg-event-fx
 ::commit-debounced
 (fn [{:keys [db]} [_ id value on-commit rf-event]]
   (let [path (instance-path id)
         st (get-in db path)]
     (if st
       (let [s1 (assoc st
                       :input/committed-value value
                       :input/dirty? false
                       :input/debounce-pending? false)]
         (emit-commit-fx {:db (assoc-in db path s1)}
                         value
                         {:on-commit on-commit :rf/event rf-event}))
       {}))))

(rf/reg-event-fx
 ::dispose
 (fn [{:keys [db]} [_ id]]
   {:db (update-in db [:cljs-components/state :text-input] dissoc id)
    ::cancel-debounce id}))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::value
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (:input/value st)))

(rf/reg-sub
 ::draft
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (:input/draft st "")))

(rf/reg-sub
 ::valid?
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (if (some? st) (:input/valid? st) true)))

(rf/reg-sub
 ::errors
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (or (:input/errors st) [])))
