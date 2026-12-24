(ns cljs-components.ui.loading
  "Thin Reagent adapters for accessible spinner and skeleton loaders."
  (:require [cljs-components.headless.primitives :as prim]
            [cljs-components.style.core :as style]))

(def ^:private spinner-keys
  [:size :label :tone :show-label? :skin :slots :slot-mode :class])

(def ^:private skeleton-keys
  [:variant :width :height :lines :skin :slots :slot-mode :class])

(defn spinner
  "Renders an accessible loading spinner with live status semantics."
  [props]
  (let [{:keys [label show-label? size tone] :as p} (or props {})
        lbl (or label "Loading...")
        slots (style/resolve-slots p :spinner
                                   {:size size :tone tone
                                    :show-label? (boolean show-label?)})
        base (merge (apply dissoc p spinner-keys)
                    (prim/spinner-attrs (assoc p :label lbl)))
        s-attrs {:data-state "loading"
                 :data-tone (name (or tone :default))}]
    [:span (style/slot-attrs slots :root s-attrs base)
     [:span (style/slot-attrs slots :ring {:aria-hidden "true"})]
     [:span (style/slot-attrs slots :label) lbl]]))

(defn- skeleton-style
  [width height]
  (cond-> {}
    width (assoc :width width)
    height (assoc :height height)))

(defn skeleton
  "Renders an aria-hidden skeleton placeholder (:line, :circle, :rect)."
  [props]
  (let [{:keys [variant lines width height] :as p} (or props {})
        v (or variant :line)
        line-n (max 1 (or lines 1))
        slots (style/resolve-slots p :skeleton {:variant v})
        base (merge (apply dissoc p skeleton-keys) (prim/skeleton-attrs p))
        s-attrs {:data-state "loading" :data-variant (name v)}
        st (skeleton-style width height)]
    (if (= :line v)
      (into [:div (style/slot-attrs slots :root s-attrs base)]
            (for [i (range line-n)]
              ^{:key i}
              [:div (style/slot-attrs slots :line nil
                                      (when (seq st) {:style st}))]))
      [:div (style/slot-attrs slots :root s-attrs
                              (cond-> base (seq st) (assoc :style st)))])))
