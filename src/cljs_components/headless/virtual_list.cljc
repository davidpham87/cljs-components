(ns cljs-components.headless.virtual-list
  "Pure .cljc fixed-height windowed virtual list math and ARIA builders."
  (:require [malli.core :as m]))

(def VirtualWindow
  "Open Malli schema for a computed virtual viewport window."
  [:map {:closed false}
   [:start-idx [:int {:min 0}]]
   [:end-idx [:int {:min 0}]]
   [:top-pad [:int {:min 0}]]
   [:bottom-pad [:int {:min 0}]]
   [:total-height [:int {:min 0}]]
   [:visible-count [:int {:min 0}]]])

(defn- safe-int
  [v fallback min-v]
  (max (long min-v) (long (or v fallback))))

(defn- calc-nonzero-window
  [n rh vh ov scroll-top]
  (let [total-h (* n rh)
        st (min (max 0 (- total-h vh)) (safe-int scroll-top 0 0))
        raw-s (long (Math/floor (/ (double st) (double rh))))
        vis (long (Math/ceil (/ (double vh) (double rh))))
        s-idx (max 0 (- raw-s ov))
        e-idx (min n (+ raw-s vis ov))
        top-pad (* s-idx rh)
        cnt (- e-idx s-idx)]
    {:start-idx s-idx :end-idx e-idx :top-pad top-pad
     :bottom-pad (max 0 (- total-h (+ top-pad (* cnt rh))))
     :total-height total-h :visible-count cnt}))

(defn compute-window
  "Computes visible row indices [start-idx, end-idx) and spacer padding."
  [{:keys [total-count row-height viewport-height scroll-top overscan]}]
  (let [n (safe-int total-count 0 0)
        rh (safe-int row-height 36 1)
        vh (safe-int viewport-height 360 1)
        ov (safe-int overscan 4 0)]
    (if (zero? n)
      {:start-idx 0 :end-idx 0 :top-pad 0 :bottom-pad 0
       :total-height 0 :visible-count 0}
      (calc-nonzero-window n rh vh ov scroll-top))))

(defn build-list-attrs
  "Builds container attributes for the virtualized list viewport."
  [{:virtual-list/keys [aria-label]}]
  {:role "list"
   :aria-label (or aria-label "Virtual list")})

(defn build-row-attrs
  "Builds ARIA positional attributes for row at 0-based idx."
  [idx total-count row-height]
  {:role "listitem"
   :aria-setsize (long total-count)
   :aria-posinset (inc (long idx))
   :style {:height (str (safe-int row-height 36 1) "px")}})

(defn valid-window?
  "Validates a computed window map against VirtualWindow."
  [w]
  (m/validate VirtualWindow w))
