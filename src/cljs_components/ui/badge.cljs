(ns cljs-components.ui.badge
  "Thin Reagent adapter for status and tag badges/chips."
  (:require [cljs-components.style.core :as style]))

(def ^:private badge-keys
  [:tone :size :variant :skin :slots :slot-mode :class])

(defn badge
  "Renders a tonal chip supporting :tone, :size (:xs/:sm/:md), and :variant."
  [props & children]
  (let [{:keys [tone size variant] :as p} (or props {})
        t (or tone :default)
        sz (or size :sm)
        v (or variant :soft)
        slots (style/resolve-slots p :badge {:tone t :size sz :variant v})
        clean (apply dissoc p badge-keys)
        s-attrs {:data-state "idle"
                 :data-tone (name t)
                 :data-size (name sz)
                 :data-variant (name v)}]
    (into [:span (style/slot-attrs slots :root s-attrs clean)] children)))
