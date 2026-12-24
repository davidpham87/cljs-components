(ns cljs-components.ui.progress
  "Thin Reagent adapter for accessible progress bars."
  (:require [cljs-components.headless.primitives :as prim]
            [cljs-components.style.core :as style]))

(defn- progress-header
  [slots lbl show-pct? val-txt]
  (when (or lbl show-pct?)
    [:div (style/slot-attrs slots :header)
     (when lbl [:span (style/slot-attrs slots :label) lbl])
     (when (and show-pct? val-txt)
       [:span (style/slot-attrs slots :value) val-txt])]))

(defn progress-bar
  "Renders a WAI-ARIA progressbar supporting indeterminate, tone, valuetext."
  [props]
  (let [{:progress/keys [tone show-pct? valuetext label] :as p} (or props {})
        {:keys [pct indeterminate?]} (prim/progress-metrics p)
        slots (style/resolve-slots p :progress {:tone tone
                                                :indeterminate? indeterminate?})
        show? (and (not indeterminate?)
                   (if (some? show-pct?) (boolean show-pct?) true))
        val-txt (or valuetext (when pct (str pct "%")))
        s-attrs (cond-> {:data-state (if indeterminate? "indeterminate" "idle")}
                  tone (assoc :data-tone (name tone)))]
    [:div (style/slot-attrs slots :root s-attrs)
     (progress-header slots label show? val-txt)
     [:div (style/slot-attrs slots :track (prim/progress-attrs p))
      [:div (style/slot-attrs slots :fill nil
                              (when-not indeterminate?
                                {:style {:width (str pct "%")}}))]]]))
