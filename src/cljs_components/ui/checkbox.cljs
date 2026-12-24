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
  [slots id err-first {:checkbox/keys [description helper]}]
  [:<>
   (when description
     [:div (style/slot-attrs slots :description nil
                             {:id (cb/description-id id)}) description])
   (when helper
     [:div (style/slot-attrs slots :helper nil
                             {:id (cb/helper-id id)}) helper])
   (when err-first
     (let [{:error/keys [message]} err-first]
       [:div (style/slot-attrs slots :error nil
                               {:id (cb/error-id id) :role "alert"})
        (str message)]))])

(defn- checkbox-input-attrs
  [slots {:checkbox/keys [indeterminate?] :as st} s-attr on-chg input-ref props]
  (let [on-ref (fn [el]
                 (reset! input-ref el)
                 (sync-indeterminate! el indeterminate?))]
    (merge (style/slot-attrs slots :input s-attr)
           (cb/build-input-attrs st props)
           {:ref on-ref :on-change on-chg})))

(defn- render-checkbox-body
  [{:checkbox/keys [id errors indeterminate?] :as st} on-chg input-ref
   {:checkbox/keys [label] :as props}]
  (let [slots (style/resolve-slots props :checkbox st)
        s-attr {:data-state (cb/data-state st)}
        in-attrs (checkbox-input-attrs slots st s-attr on-chg input-ref props)]
    (sync-indeterminate! @input-ref indeterminate?)
    [:div (style/slot-attrs slots :root s-attr)
     [:div (style/slot-attrs slots :control s-attr)
      [:input in-attrs]
      [:span (style/slot-attrs slots :indicator s-attr {:aria-hidden "true"})]
      (when label
        [:label (style/slot-attrs slots :label s-attr {:for id}) label])]
     [render-checkbox-feedback slots id (first errors) props]]))

(defn- checkbox-reframe
  [rf-id {:checkbox/keys [checked? indeterminate? error] :as props}]
  (r/with-let [input-ref (atom nil)
               _ (rf/dispatch-sync [::rf-cb/init rf-id props])]
    (when (or (contains? props :checkbox/checked?)
              (contains? props :checkbox/indeterminate?))
      (rf/dispatch-sync
       [::rf-cb/reconcile rf-id checked? indeterminate? props]))
    (let [raw-st (or @(rf/subscribe [::rf-cb/state rf-id])
                     (cb/init-state props))
          st (if (contains? props :checkbox/error)
               (cb/reconcile-error raw-st error)
               raw-st)
          on-chg #(rf/dispatch-sync [::rf-cb/toggle rf-id props])]
      (render-checkbox-body st on-chg input-ref props))
    (finally (rf/dispatch [::rf-cb/dispose rf-id]))))

(defn- sync-local-checkbox!
  [st-atom {:checkbox/keys [checked? indeterminate? error] :as props}]
  (when (or (contains? props :checkbox/checked?)
            (contains? props :checkbox/indeterminate?))
    (let [cur @st-atom
          nxt (cb/reconcile-external cur checked? indeterminate?)]
      (when-not (identical? cur nxt) (reset! st-atom nxt))))
  (when (contains? props :checkbox/error)
    (let [cur @st-atom
          nxt (cb/reconcile-error cur error)]
      (when-not (identical? cur nxt) (reset! st-atom nxt)))))

(defn- checkbox-local
  [{:checkbox/keys [disabled?] :keys [on-change] :as props}]
  (r/with-let [st-atom (r/atom (cb/init-state props))
               input-ref (atom nil)]
    (sync-local-checkbox! st-atom props)
    (let [on-chg (fn [_]
                   (let [{:checkbox/keys [checked?] :as nxt}
                         (swap! st-atom cb/toggle (boolean disabled?))]
                     (when on-change
                       (on-change checked?))))]
      (render-checkbox-body @st-atom on-chg input-ref props))))

(defn checkbox
  "Renders a tri-state checkbox (Controlled or Re-frame via :rf/id)."
  [{rf-id :rf/id :as props}]
  (if rf-id
    [checkbox-reframe rf-id props]
    [checkbox-local props]))

(defn- render-group-item
  [group-id st
   {opt-val :option/value opt-lbl :option/label
    opt-dis? :option/disabled? opt-desc :option/description}
   on-toggle {grp-dis? :checkbox-group/disabled? :keys [skin]}]
  (let [dis? (boolean (or grp-dis? opt-dis?))
        item-id (str group-id "-opt-" (hash opt-val))]
    ^{:key item-id}
    [checkbox {:checkbox/id item-id
               :checkbox/label (or opt-lbl (str opt-val))
               :checkbox/description opt-desc
               :checkbox/checked? (cb/group-selected? st opt-val)
               :checkbox/disabled? dis?
               :skin skin
               :on-change #(when-not dis? (on-toggle opt-val))}]))

(defn- render-group-feedback
  [slots id err-first {:checkbox-group/keys [helper]}]
  [:<>
   (when helper
     [:div (style/slot-attrs slots :helper nil
                             {:id (cb/helper-id id)}) helper])
   (when err-first
     (let [{:error/keys [message]} err-first]
       [:div (style/slot-attrs slots :error nil
                               {:id (cb/error-id id) :role "alert"})
        (str message)]))])

(defn- render-group-body
  [{:checkbox-group/keys [id errors valid?] :as st} on-toggle
   {:checkbox-group/keys [options legend] :as props}]
  (let [slots (style/resolve-slots props :checkbox-group st)
        s-attr {:data-state (if (false? valid?) "invalid" "idle")}
        items (or options [])]
    [:fieldset (merge (style/slot-attrs slots :root s-attr)
                      (cb/build-group-attrs st props))
     (when legend
       [:legend (style/slot-attrs slots :legend) legend])
     [:div (style/slot-attrs slots :items)
      (doall (map #(render-group-item id st % on-toggle props) items))]
     [render-group-feedback slots id (first errors) props]]))

(defn- checkbox-group-reframe
  [rf-id {:checkbox-group/keys [values error] :as props}]
  (r/with-let [_ (rf/dispatch-sync [::rf-cb/init-group rf-id props])]
    (when (contains? props :checkbox-group/values)
      (rf/dispatch-sync [::rf-cb/reconcile-group rf-id values props]))
    (let [raw-st (or @(rf/subscribe [::rf-cb/group-state rf-id])
                     (cb/init-group-state props))
          st (if (contains? props :checkbox-group/error)
               (cb/reconcile-group-error raw-st error)
               raw-st)
          on-tog #(rf/dispatch-sync [::rf-cb/toggle-group-value rf-id % props])]
      (render-group-body st on-tog props))
    (finally (rf/dispatch [::rf-cb/dispose-group rf-id]))))

(defn- checkbox-group-local
  [{:checkbox-group/keys [values error] :keys [on-change] :as props}]
  (r/with-let [st-atom (r/atom (cb/init-group-state props))]
    (when (contains? props :checkbox-group/values)
      (let [cur @st-atom
            nxt (cb/reconcile-group-external cur values)]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (when (contains? props :checkbox-group/error)
      (let [cur @st-atom
            nxt (cb/reconcile-group-error cur error)]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (let [on-tog (fn [v]
                   (let [{:checkbox-group/keys [values] :as nxt}
                         (swap! st-atom cb/toggle-group-value v)]
                     (when on-change
                       (on-change values))))]
      (render-group-body @st-atom on-tog props))))

(defn checkbox-group
  "Renders an accessible fieldset checkbox group (Controlled or Re-frame)."
  [{rf-id :rf/id :as props}]
  (if rf-id
    [checkbox-group-reframe rf-id props]
    [checkbox-group-local props]))
