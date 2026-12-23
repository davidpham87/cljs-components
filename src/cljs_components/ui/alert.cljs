(ns cljs-components.ui.alert
  "Thin Reagent adapter for semantic alerts and callouts."
  (:require [cljs-components.headless.primitives :as prim]
            [cljs-components.style.core :as style]))

(def ^:private alert-keys
  [:alert/id :alert/tone :alert/title :alert/description :alert/footer
   :alert/compact? :alert/on-dismiss :alert/dismiss-label
   :skin :slots :slot-mode :class])

(defn- dismiss-btn
  [slots dismiss-fn label]
  (when dismiss-fn
    [:button (style/slot-attrs slots :dismiss nil
                               {:type "button"
                                :aria-label (or label "Dismiss")
                                :on-click dismiss-fn})
     "×"]))

(defn alert
  "Renders an accessible alert/callout with role=alert or role=status."
  [props & children]
  (let [p (or props {})
        tone (or (:alert/tone p) :info)
        compact? (boolean (:alert/compact? p))
        slots (style/resolve-slots p :alert {:tone tone :compact? compact?})
        s-attrs (cond-> {:data-state "idle"}
                  compact? (assoc :data-compact "true"))
        base (merge (apply dissoc p alert-keys) (prim/alert-attrs p))]
    [:div (style/slot-attrs slots :root s-attrs base)
     (when-let [t (:alert/title p)] [:div (style/slot-attrs slots :title) t])
     (dismiss-btn slots (:alert/on-dismiss p) (:alert/dismiss-label p))
     (when-let [d (:alert/description p)]
       [:p (style/slot-attrs slots :description) d])
     (when (seq children) (into [:div (style/slot-attrs slots :body)] children))
     (when-let [f (:alert/footer p)]
       [:div (style/slot-attrs slots :footer) f])]))
