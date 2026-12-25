(ns cljs-components.rf.form-controller
  "Opt-in isolated Re-frame state slice for form controller."
  (:require [cljs-components.headless.form-controller :as fc]
            [cljs-components.rf.fx :as fx]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  (fx/instance-path :form-controller id))

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (fc/init-state (assoc props
                            :form/id (or (:form/id props) (str id))))))

(rf/reg-fx
 ::invoke-callback
 (fn [{:keys [callback values]}]
   (fx/invoke-callback! {:callback callback :value values})))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path
                 (fc/init-state
                  (assoc props :form/id (or (:form/id props) (str id)))))))))

(rf/reg-event-db
 ::set-field
 (fn [db [_ id field value props]]
   (assoc-in db (instance-path id)
             (fc/set-field (ensure-state db id props) field value
                           (:form/schema props)))))

(rf/reg-event-db
 ::touch-field
 (fn [db [_ id field props]]
   (assoc-in db (instance-path id)
             (fc/touch-field (ensure-state db id props) field
                             (:form/schema props)))))

(rf/reg-event-db
 ::validate
 (fn [db [_ id props]]
   (assoc-in db (instance-path id)
             (fc/validate-form (ensure-state db id props)
                               (:form/schema props)))))

(rf/reg-event-db
 ::reset
 (fn [db [_ id new-initial props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id)
               (if (some? new-initial)
                 (fc/reset-form st new-initial)
                 (fc/reset-form st))))))

(rf/reg-event-db
 ::set-submitting
 (fn [db [_ id submitting? props]]
   (assoc-in db (instance-path id)
             (fc/set-submitting (ensure-state db id props) submitting?))))

(rf/reg-event-fx
 ::submit
 (fn [{:keys [db]} [_ id props]]
   (let [st (ensure-state db id props)
         {:keys [state valid?]} (fc/submit-form st (:form/schema props))
         cb (:on-submit props)
         ev (:rf/event props)]
     (cond-> {:db (assoc-in db (instance-path id) state)}
       (and valid? (fn? cb))
       (assoc ::invoke-callback {:callback cb :values (:form/values state)})
       (and valid? ev)
       (assoc :dispatch (conj ev (:form/values state)))))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :form-controller] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::values
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (or (:form/values st) {})))

(rf/reg-sub
 ::errors
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (or (:form/errors st) {})))

(rf/reg-sub
 ::dirty?
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (if st (fc/dirty? st) false)))
