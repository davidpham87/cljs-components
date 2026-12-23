(ns cljs-components.ui.switch
  "Thin Reagent adapter for WAI-ARIA toggle switch (<button role='switch'>)."
  (:require [cljs-components.headless.switch :as sw]
            [cljs-components.rf.switch :as rf-sw]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- render-switch-body
  [st on-toggle props]
  (let [slots (style/resolve-slots props :switch st)
        id (:switch/id st)
        s-attr {:data-state (sw/data-state st)}
        btn-attrs (merge (style/slot-attrs slots :control s-attr)
                         (sw/build-control-attrs st props)
                         {:on-click on-toggle})]
    [:div (style/slot-attrs slots :root s-attr)
     [:button btn-attrs
      [:span (style/slot-attrs slots :thumb s-attr {:aria-hidden "true"})]]
     (when-let [lbl (:switch/label props)]
       [:label (style/slot-attrs slots :label s-attr
                                 {:id (sw/label-id id) :for id})
        lbl])
     (when-let [desc (:switch/description props)]
       [:div (style/slot-attrs slots :description nil
                               {:id (sw/description-id id)})
        desc])]))

(defn- switch-reframe
  [rf-id props]
  (r/with-let [_ (rf/dispatch-sync [::rf-sw/init rf-id props])]
    (when (contains? props :switch/checked?)
      (rf/dispatch-sync [::rf-sw/reconcile rf-id
                         (:switch/checked? props) props]))
    (let [st (or @(rf/subscribe [::rf-sw/state rf-id])
                 (sw/init-state props))
          on-toggle #(when-not (:switch/disabled? props)
                       (rf/dispatch-sync [::rf-sw/toggle rf-id props]))]
      (render-switch-body st on-toggle props))
    (finally (rf/dispatch [::rf-sw/dispose rf-id]))))

(defn- switch-local
  [props]
  (r/with-let [st-atom (r/atom (sw/init-state props))]
    (when (contains? props :switch/checked?)
      (let [cur @st-atom
            nxt (sw/reconcile-external cur (:switch/checked? props))]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (let [on-toggle (fn [_]
                      (when-not (:switch/disabled? props)
                        (let [nxt (swap! st-atom sw/toggle false)]
                          (when-let [f (:on-change props)]
                            (f (:switch/checked? nxt))))))]
      (render-switch-body @st-atom on-toggle props))))

(defn switch
  "Renders an accessible switch (Controlled or Re-frame via :rf/id)."
  [props]
  (if-let [rf-id (:rf/id props)]
    [switch-reframe rf-id props]
    [switch-local props]))
