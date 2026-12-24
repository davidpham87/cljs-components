(ns cljs-components.ui.empty-state
  "Thin Reagent adapter for reusable zero-data empty-state surfaces."
  (:require [cljs-components.style.core :as style]))

(def ^:private empty-keys
  [:empty/title :empty/description :empty/icon :empty/actions :empty/role
   :skin :slots :slot-mode :class])

(defn empty-state
  "Renders an empty-state callout with optional icon, copy, and actions."
  [props]
  (let [{:empty/keys [role icon title description actions] :as p} (or props {})
        slots (style/resolve-slots p :empty-state {})
        base (cond-> (apply dissoc p empty-keys) role (assoc :role role))]
    [:section (style/slot-attrs slots :root {:data-state "idle"} base)
     (when icon
       [:div (style/slot-attrs slots :icon {:aria-hidden "true"}) icon])
     (when title [:h3 (style/slot-attrs slots :title) title])
     (when description [:p (style/slot-attrs slots :description) description])
     (when actions [:div (style/slot-attrs slots :actions) actions])]))
