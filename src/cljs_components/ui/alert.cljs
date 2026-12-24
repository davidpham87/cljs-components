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
  (let [{:alert/keys [tone compact? title on-dismiss dismiss-label
                      description footer] :as p} (or props {})
        t (or tone :info)
        cmp? (boolean compact?)
        slots (style/resolve-slots p :alert {:tone t :compact? cmp?})
        s-attrs (cond-> {:data-state "idle"}
                  cmp? (assoc :data-compact "true"))
        base (merge (apply dissoc p alert-keys) (prim/alert-attrs p))]
    [:div (style/slot-attrs slots :root s-attrs base)
     (when title [:div (style/slot-attrs slots :title) title])
     (dismiss-btn slots on-dismiss dismiss-label)
     (when description [:p (style/slot-attrs slots :description) description])
     (when (seq children) (into [:div (style/slot-attrs slots :body)] children))
     (when footer [:div (style/slot-attrs slots :footer) footer])]))
