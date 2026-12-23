(ns cljs-components.ui.badge
  "Thin Reagent adapter for status and tag badges/chips."
  (:require [cljs-components.style.core :as style]))

(def ^:private badge-keys
  [:tone :size :variant :skin :slots :slot-mode :class])

(defn badge
  "Renders a tonal chip supporting :tone, :size (:xs/:sm/:md), and :variant."
  [props & children]
  (let [p (or props {})
        tone (or (:tone p) :default)
        size (or (:size p) :sm)
        variant (or (:variant p) :soft)
        slots (style/resolve-slots p :badge {:tone tone
                                             :size size
                                             :variant variant})
        clean (apply dissoc p badge-keys)
        s-attrs {:data-state "idle"
                 :data-tone (name tone)
                 :data-size (name size)
                 :data-variant (name variant)}]
    (into [:span (style/slot-attrs slots :root s-attrs clean)] children)))
