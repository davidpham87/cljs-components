(ns cljs-components.ui.form-controller
  "Thin Reagent Malli-backed form orchestrator with alert error summary."
  (:require [cljs-components.headless.form-controller :as fc]
            [cljs-components.rf.form-controller :as rf-fc]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- error-summary
  [slots st props]
  (let [errs (:form/errors st)
        show? (and (not= false (:form/show-summary? props))
                   (:form/submitted? st)
                   (seq errs))]
    (when show?
      [:div (style/slot-attrs slots :summary nil {:role "alert"})
       [:div (style/slot-attrs slots :summary-title)
        (or (:form/summary-title props) "Please fix the following errors:")]
       [:ul (style/slot-attrs slots :summary-list)
        (for [[k msg] errs]
          ^{:key (str k)}
          [:li (style/slot-attrs slots :summary-item)
           (str (name k) ": " msg)])]])))

(defn- ctx-map
  [st handlers]
  {:values (:form/values st)
   :errors (:form/errors st)
   :touched (:form/touched st)
   :dirty? (fc/dirty? st)
   :dirty-fields (fc/dirty-fields st)
   :submitted? (:form/submitted? st)
   :submitting? (:form/submitting? st)
   :set-field! (:set-field! handlers)
   :touch-field! (:touch-field! handlers)
   :submit! (:submit! handlers)
   :reset! (:reset! handlers)})

(defn- render-form
  [st props handlers render-fn]
  (let [slots (style/resolve-slots props :form-controller st)
        ds {:data-state (cond (:form/submitting? st) "submitting"
                              (and (:form/submitted? st)
                                   (seq (:form/errors st))) "invalid"
                              (fc/dirty? st) "dirty"
                              :else "idle")}]
    [:form (merge (style/slot-attrs slots :root ds {:id (:form/id st)
                                                    :noValidate true})
                  {:on-submit (fn [^js e]
                                (.preventDefault e)
                                ((:submit! handlers)))})
     (error-summary slots st props)
     [:div (style/slot-attrs slots :body)
      (when (fn? render-fn)
        (render-fn (ctx-map st handlers)))]]))

(defn- rf-handlers
  [rf-id props]
  {:set-field! #(rf/dispatch-sync [::rf-fc/set-field rf-id %1 %2 props])
   :touch-field! #(rf/dispatch-sync [::rf-fc/touch-field rf-id % props])
   :submit! #(rf/dispatch-sync [::rf-fc/submit rf-id props])
   :reset! (fn [& [init-m]]
             (rf/dispatch-sync [::rf-fc/reset rf-id init-m props]))})

(defn- local-handlers
  [st-atom props]
  {:set-field! #(swap! st-atom fc/set-field %1 %2 (:form/schema props))
   :touch-field! #(swap! st-atom fc/touch-field % (:form/schema props))
   :submit! (fn []
              (let [{:keys [state valid?]}
                    (fc/submit-form @st-atom (:form/schema props))]
                (reset! st-atom state)
                (when (and valid? (fn? (:on-submit props)))
                  ((:on-submit props) (:form/values state)))))
   :reset! (fn [& [init-m]]
             (swap! st-atom #(if (some? init-m)
                               (fc/reset-form % init-m)
                               (fc/reset-form %))))})

(defn- form-reframe
  [rf-id props render-fn]
  (r/with-let [_ (rf/dispatch-sync [::rf-fc/init rf-id props])]
    (let [st (or @(rf/subscribe [::rf-fc/state rf-id])
                 (fc/init-state props))]
      (render-form st props (rf-handlers rf-id props) render-fn))
    (finally (rf/dispatch [::rf-fc/dispose rf-id]))))

(defn form-controller
  "Renders a Malli-validated <form noValidate> orchestrator."
  [props render-fn]
  (if-let [rf-id (:rf/id props)]
    [form-reframe rf-id props render-fn]
    (r/with-let [st-atom (r/atom (fc/init-state props))]
      (render-form @st-atom props (local-handlers st-atom props) render-fn))))
