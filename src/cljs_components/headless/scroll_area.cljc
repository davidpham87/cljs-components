(ns cljs-components.headless.scroll-area
  "Pure .cljc scroll overflow shadow metrics and ARIA builders."
  (:require [malli.core :as m]))

(def ScrollMetrics
  "Malli schema for directional overflow shadow flags."
  [:map {:closed false}
   [:has-top? :boolean]
   [:has-bottom? :boolean]
   [:has-start? :boolean]
   [:has-end? :boolean]])

(defn init-metrics
  "Returns initial all-false scroll shadow flags."
  []
  {:has-top? false
   :has-bottom? false
   :has-start? false
   :has-end? false})

(defn scroll-metrics
  "Computes directional overflow affordances with tolerance (default 1px)."
  ([dims]
   (scroll-metrics dims 1))
  ([{:keys [scroll-top scroll-height client-height
            scroll-left scroll-width client-width]} tolerance]
   (let [tol (max 0 (or tolerance 1))
         st (max 0 (or scroll-top 0))
         sh (max 0 (or scroll-height 0))
         ch (max 0 (or client-height 0))
         sl (max 0 (or scroll-left 0))
         sw (max 0 (or scroll-width 0))
         cw (max 0 (or client-width 0))]
     {:has-top? (> st tol)
      :has-bottom? (> (- sh ch st) tol)
      :has-start? (> sl tol)
      :has-end? (> (- sw cw sl) tol)})))

(defn build-root-attrs
  "Builds scroll-area root data attributes reflecting active overflow edges."
  [metrics props]
  (let [orient (if-let [o (:scroll/orientation props)]
                 (name o) "both")]
    {:data-orientation orient
     :data-scrolled-top (if (:has-top? metrics) "true" "false")
     :data-scrolled-bottom (if (:has-bottom? metrics) "true" "false")
     :data-scrolled-start (if (:has-start? metrics) "true" "false")
     :data-scrolled-end (if (:has-end? metrics) "true" "false")}))

(defn build-viewport-attrs
  "Builds keyboard-focusable viewport attributes with optional size limits."
  [props]
  (let [st (cond-> {}
             (:scroll/max-height props)
             (assoc :maxHeight (:scroll/max-height props))
             (:scroll/max-width props)
             (assoc :maxWidth (:scroll/max-width props)))]
    (cond-> {:tab-index 0
             :aria-label (or (:scroll/aria-label props) "Scrollable area")}
      (seq st) (assoc :style st))))

(defn valid-metrics?
  "Validates a metrics map against ScrollMetrics."
  [metrics]
  (m/validate ScrollMetrics metrics))
