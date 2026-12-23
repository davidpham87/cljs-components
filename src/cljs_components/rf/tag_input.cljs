(ns cljs-components.rf.tag-input
  "Opt-in isolated Re-frame state slice for tag-input instances."
  (:require [cljs-components.headless.tag-input :as ti]
            [re-frame.core :as rf]))

(defn- instance-path
  [id]
  [:cljs-components/state :tag-input id])

(rf/reg-fx
 ::invoke-callback
 (fn [{:keys [callback value]}]
   (when (fn? callback)
     (callback value))))

(defn- ensure-state
  [db id props]
  (or (get-in db (instance-path id))
      (ti/init-state
       (assoc props :tag-input/id (or (:tag-input/id props) (str id))))))

(defn- emit-tags-fx
  [db id old-st nxt props]
  (let [changed? (not= (:tag-input/tags old-st) (:tag-input/tags nxt))
        tags (:tag-input/tags nxt)
        f (:on-change props)
        ev (:rf/event props)]
    (cond-> {:db (assoc-in db (instance-path id) nxt)}
      (and changed? (fn? f))
      (assoc ::invoke-callback {:callback f :value tags})
      (and changed? ev)
      (assoc :dispatch (conj ev tags)))))

(rf/reg-event-db
 ::init
 (fn [db [_ id props]]
   (let [path (instance-path id)]
     (if (get-in db path)
       db
       (assoc-in db path (ensure-state db id props))))))

(rf/reg-event-db
 ::set-draft
 (fn [db [_ id draft props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id) (ti/set-draft st draft)))))

(rf/reg-event-fx
 ::add
 (fn [{:keys [db]} [_ id raw props]]
   (let [st (ensure-state db id props)
         nxt (ti/add-tag st raw props)]
     (emit-tags-fx db id st nxt props))))

(rf/reg-event-fx
 ::remove
 (fn [{:keys [db]} [_ id idx props]]
   (let [st (ensure-state db id props)
         nxt (ti/remove-tag st idx)]
     (emit-tags-fx db id st nxt props))))

(rf/reg-event-fx
 ::key-down
 (fn [{:keys [db]} [_ id key-name props]]
   (let [st (ensure-state db id props)
         {:keys [state]} (ti/on-key-down st key-name props)]
     (emit-tags-fx db id st state props))))

(rf/reg-event-db
 ::reconcile
 (fn [db [_ id ext-tags props]]
   (let [st (ensure-state db id props)]
     (assoc-in db (instance-path id)
               (ti/reconcile-external st ext-tags)))))

(rf/reg-event-db
 ::dispose
 (fn [db [_ id]]
   (update-in db [:cljs-components/state :tag-input] dissoc id)))

(rf/reg-sub
 ::state
 (fn [db [_ id]]
   (get-in db (instance-path id))))

(rf/reg-sub
 ::tags
 (fn [[_ id]] (rf/subscribe [::state id]))
 (fn [st _] (vec (:tag-input/tags st))))
