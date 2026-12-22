(ns cljs-components.ui.progress
  "Thin Reagent adapter for accessible progress bars."
  (:require [cljs-components.headless.primitives :as prim]
            [cljs-components.style.core :as style]))

(defn progress-bar
  "Renders a WAI-ARIA progressbar with clamped percentage width."
  [props]
  (let [p (or props {})
        {:keys [pct]} (prim/progress-metrics p)
        slots (style/resolve-slots p :progress {})
        show-pct? (if (some? (:progress/show-pct? p))
                    (boolean (:progress/show-pct? p))
                    true)
        lbl (:progress/label p)]
    [:div (style/slot-attrs slots :root {:data-state "idle"})
     (when (or lbl show-pct?)
       [:div (style/slot-attrs slots :header)
        (when lbl [:span (style/slot-attrs slots :label) lbl])
        (when show-pct?
          [:span (style/slot-attrs slots :value) (str pct "%")])])
     [:div (style/slot-attrs slots :track (prim/progress-attrs p))
      [:div (style/slot-attrs slots :fill nil
                              {:style {:width (str pct "%")}})]]]))
