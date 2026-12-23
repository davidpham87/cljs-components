(ns cljs-components.ui.checkbox
  "Thin Reagent adapters for tri-state checkbox and checkbox-group."
  (:require [cljs-components.headless.checkbox :as cb]
            [cljs-components.rf.checkbox :as rf-cb]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- sync-indeterminate!
  [^js el indet?]
  (when el
    (set! (.-indeterminate el) (boolean indet?))))

(defn- render-checkbox-feedback
  [slots id err-first props]
  [:<>
   (when-let [desc (:checkbox/description props)]
     [:div (style/slot-attrs slots :description nil
                             {:id (cb/description-id id)}) desc])
   (when-let [help (:checkbox/helper props)]
     [:div (style/slot-attrs slots :helper nil
                             {:id (cb/helper-id id)}) help])
   (when err-first
     [:div (style/slot-attrs slots :error nil
                             {:id (cb/error-id id) :role "alert"})
      (str (:error/message err-first))])])

(defn- checkbox-input-attrs
  [slots st s-attr on-chg input-ref props]
  (let [on-ref (fn [el]
                 (reset! input-ref el)
                 (sync-indeterminate! el (:checkbox/indeterminate? st)))]
    (merge (style/slot-attrs slots :input s-attr)
           (cb/build-input-attrs st props)
           {:ref on-ref :on-change on-chg})))

(defn- render-checkbox-body
  [st on-chg input-ref props]
  (let [slots (style/resolve-slots props :checkbox st)
        id (:checkbox/id st)
        s-attr {:data-state (cb/data-state st)}
        err-first (first (:checkbox/errors st))
        in-attrs (checkbox-input-attrs slots st s-attr on-chg input-ref props)]
    (sync-indeterminate! @input-ref (:checkbox/indeterminate? st))
    [:div (style/slot-attrs slots :root s-attr)
     [:div (style/slot-attrs slots :control s-attr)
      [:input in-attrs]
      [:span (style/slot-attrs slots :indicator s-attr {:aria-hidden "true"})]
      (when-let [lbl (:checkbox/label props)]
        [:label (style/slot-attrs slots :label s-attr {:for id}) lbl])]
     [render-checkbox-feedback slots id err-first props]]))

(defn- checkbox-reframe
  [rf-id props]
  (r/with-let [input-ref (atom nil)
               _ (rf/dispatch-sync [::rf-cb/init rf-id props])]
    (when (or (contains? props :checkbox/checked?)
              (contains? props :checkbox/indeterminate?))
      (rf/dispatch-sync [::rf-cb/reconcile rf-id
                         (:checkbox/checked? props)
                         (:checkbox/indeterminate? props)
                         props]))
    (let [raw-st (or @(rf/subscribe [::rf-cb/state rf-id])
                     (cb/init-state props))
          st (if (contains? props :checkbox/error)
               (cb/reconcile-error raw-st (:checkbox/error props))
               raw-st)
          on-chg #(rf/dispatch-sync [::rf-cb/toggle rf-id props])]
      (render-checkbox-body st on-chg input-ref props))
    (finally (rf/dispatch [::rf-cb/dispose rf-id]))))

(defn- sync-local-checkbox!
  [st-atom props]
  (when (or (contains? props :checkbox/checked?)
            (contains? props :checkbox/indeterminate?))
    (let [cur @st-atom
          nxt (cb/reconcile-external cur
                                     (:checkbox/checked? props)
                                     (:checkbox/indeterminate? props))]
      (when-not (identical? cur nxt) (reset! st-atom nxt))))
  (when (contains? props :checkbox/error)
    (let [cur @st-atom
          nxt (cb/reconcile-error cur (:checkbox/error props))]
      (when-not (identical? cur nxt) (reset! st-atom nxt)))))

(defn- checkbox-local
  [props]
  (r/with-let [st-atom (r/atom (cb/init-state props))
               input-ref (atom nil)]
    (sync-local-checkbox! st-atom props)
    (let [on-chg (fn [_]
                   (let [nxt (swap! st-atom cb/toggle
                                    (boolean (:checkbox/disabled? props)))]
                     (when-let [f (:on-change props)]
                       (f (:checkbox/checked? nxt)))))]
      (render-checkbox-body @st-atom on-chg input-ref props))))

(defn checkbox
  "Renders a tri-state checkbox (Controlled or Re-frame via :rf/id)."
  [props]
  (if-let [rf-id (:rf/id props)]
    [checkbox-reframe rf-id props]
    [checkbox-local props]))

(defn- render-group-item
  [group-id st item on-toggle props]
  (let [val (:option/value item)
        lbl (or (:option/label item) (str val))
        dis? (boolean (or (:checkbox-group/disabled? props)
                          (:option/disabled? item)))
        item-id (str group-id "-opt-" (hash val))]
    ^{:key item-id}
    [checkbox {:checkbox/id item-id
               :checkbox/label lbl
               :checkbox/description (:option/description item)
               :checkbox/checked? (cb/group-selected? st val)
               :checkbox/disabled? dis?
               :skin (:skin props)
               :on-change #(when-not dis? (on-toggle val))}]))

(defn- render-group-feedback
  [slots id err-first props]
  [:<>
   (when-let [help (:checkbox-group/helper props)]
     [:div (style/slot-attrs slots :helper nil
                             {:id (cb/helper-id id)}) help])
   (when err-first
     [:div (style/slot-attrs slots :error nil
                             {:id (cb/error-id id) :role "alert"})
      (str (:error/message err-first))])])

(defn- render-group-body
  [st on-toggle props]
  (let [slots (style/resolve-slots props :checkbox-group st)
        id (:checkbox-group/id st)
        err-first (first (:checkbox-group/errors st))
        s-attr {:data-state (if (false? (:checkbox-group/valid? st))
                              "invalid" "idle")}
        items (or (:checkbox-group/options props) [])]
    [:fieldset (merge (style/slot-attrs slots :root s-attr)
                      (cb/build-group-attrs st props))
     (when-let [legend (:checkbox-group/legend props)]
       [:legend (style/slot-attrs slots :legend) legend])
     [:div (style/slot-attrs slots :items)
      (doall (map #(render-group-item id st % on-toggle props) items))]
     [render-group-feedback slots id err-first props]]))

(defn- checkbox-group-reframe
  [rf-id props]
  (r/with-let [_ (rf/dispatch-sync [::rf-cb/init-group rf-id props])]
    (when (contains? props :checkbox-group/values)
      (rf/dispatch-sync [::rf-cb/reconcile-group rf-id
                         (:checkbox-group/values props) props]))
    (let [raw-st (or @(rf/subscribe [::rf-cb/group-state rf-id])
                     (cb/init-group-state props))
          st (if (contains? props :checkbox-group/error)
               (cb/reconcile-group-error raw-st (:checkbox-group/error props))
               raw-st)
          on-tog #(rf/dispatch-sync [::rf-cb/toggle-group-value rf-id % props])]
      (render-group-body st on-tog props))
    (finally (rf/dispatch [::rf-cb/dispose-group rf-id]))))

(defn- checkbox-group-local
  [props]
  (r/with-let [st-atom (r/atom (cb/init-group-state props))]
    (when (contains? props :checkbox-group/values)
      (let [cur @st-atom
            nxt (cb/reconcile-group-external
                 cur (:checkbox-group/values props))]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (when (contains? props :checkbox-group/error)
      (let [cur @st-atom
            nxt (cb/reconcile-group-error cur (:checkbox-group/error props))]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (let [on-tog (fn [v]
                   (let [nxt (swap! st-atom cb/toggle-group-value v)]
                     (when-let [f (:on-change props)]
                       (f (:checkbox-group/values nxt)))))]
      (render-group-body @st-atom on-tog props))))

(defn checkbox-group
  "Renders an accessible fieldset checkbox group (Controlled or Re-frame)."
  [props]
  (if-let [rf-id (:rf/id props)]
    [checkbox-group-reframe rf-id props]
    [checkbox-group-local props]))
