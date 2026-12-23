(ns cljs-components.ui.empty-state
  "Thin Reagent adapter for reusable zero-data empty-state surfaces."
  (:require [cljs-components.style.core :as style]))

(def ^:private empty-keys
  [:empty/title :empty/description :empty/icon :empty/actions :empty/role
   :skin :slots :slot-mode :class])

(defn empty-state
  "Renders an empty-state callout with optional icon, copy, and actions."
  [props]
  (let [p (or props {})
        slots (style/resolve-slots p :empty-state {})
        base (cond-> (apply dissoc p empty-keys)
               (:empty/role p) (assoc :role (:empty/role p)))]
    [:section (style/slot-attrs slots :root {:data-state "idle"} base)
     (when-let [icon (:empty/icon p)]
       [:div (style/slot-attrs slots :icon {:aria-hidden "true"}) icon])
     (when-let [title (:empty/title p)]
       [:h3 (style/slot-attrs slots :title) title])
     (when-let [desc (:empty/description p)]
       [:p (style/slot-attrs slots :description) desc])
     (when-let [actions (:empty/actions p)]
       [:div (style/slot-attrs slots :actions) actions])]))
