(ns cljs-components.ui.badge
  "Thin Reagent adapter for status and tag badges/chips."
  (:require [cljs-components.style.core :as style]))

(defn badge
  "Renders a tonal status or tag chip with optional :tone."
  [props & children]
  (let [p (or props {})
        tone (or (:tone p) :default)
        slots (style/resolve-slots p :badge {:tone tone})
        clean (dissoc p :tone :skin :slots :slot-mode :class)
        s-attrs {:data-state "idle" :data-tone (name tone)}]
    (into [:span (style/slot-attrs slots :root s-attrs clean)] children)))
