(ns cljs-components.ui.alert
  "Thin Reagent adapter for semantic alerts and callouts."
  (:require [cljs-components.headless.primitives :as prim]
            [cljs-components.style.core :as style]))

(defn alert
  "Renders an accessible alert/callout with role=alert or role=status."
  [props & children]
  (let [p (or props {})
        tone (or (:alert/tone p) :info)
        slots (style/resolve-slots p :alert {:tone tone})
        a-attrs (prim/alert-attrs p)]
    [:div (style/slot-attrs slots :root a-attrs)
     (when-let [title (:alert/title p)]
       [:div (style/slot-attrs slots :title) title])
     (when-let [desc (:alert/description p)]
       [:p (style/slot-attrs slots :description) desc])
     (when (seq children)
       (into [:div (style/slot-attrs slots :body)] children))
     (when-let [footer (:alert/footer p)]
       [:div (style/slot-attrs slots :footer) footer])]))
