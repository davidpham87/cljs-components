(ns cljs-components.headless.slider
  "Pure .cljc single and dual-thumb range slider math, state, and ARIA."
  (:require [malli.core :as m]))

(def SliderState
  "Open Malli schema for a headless slider instance."
  [:map {:closed false}
   [:slider/id :string]
   [:slider/mode [:enum :single :range]]
   [:slider/min number?]
   [:slider/max number?]
   [:slider/step number?]
   [:slider/value :any]
   [:slider/active-thumb [:maybe :int]]
   [:slider/last-external :any]])

(defn clamp-val
  "Clamps numeric value v into inclusive [lo, hi]."
  [v lo hi]
  (let [a (min (double lo) (double hi))
        b (max (double lo) (double hi))]
    (max a (min b (double v)))))

(defn snap-step
  "Snaps numeric value v to step grid anchored at min-v, clamped to [min, max]."
  [v min-v max-v step]
  (let [s (if (and step (pos? (double step))) (double step) 1.0)
        lo (double min-v)
        hi (double (max lo max-v))
        clamped (clamp-val v lo hi)
        steps (Math/round (/ (- clamped lo) s))
        snapped (+ lo (* steps s))
        rounded (/ (Math/round (* snapped 1000000.0)) 1000000.0)]
    (clamp-val rounded lo hi)))

(defn- clean-num
  [x]
  (let [d (double x)]
    (if (== d (Math/floor d)) (long d) d)))

(defn percent
  "Maps value v to percentage [0, 100] inside [min-v, max-v]."
  [v min-v max-v]
  (let [span (- (double max-v) (double min-v))]
    (if (<= span 0.0)
      0.0
      (clamp-val (* 100.0 (/ (- (double v) (double min-v)) span)) 0.0 100.0))))

(defn ratio->value
  "Maps pointer ratio [0, 1] onto stepped slider value."
  [ratio min-v max-v step]
  (let [r (clamp-val ratio 0.0 1.0)
        raw (+ (double min-v) (* r (- (double max-v) (double min-v))))]
    (clean-num (snap-step raw min-v max-v step))))

(defn normalize-range
  "Normalizes dual-thumb [lo hi] tuple so min <= lo <= hi <= max."
  [val min-v max-v step]
  (let [[r0 r1] (if (sequential? val)
                  [(or (first val) min-v) (or (second val) max-v)]
                  [min-v (or val max-v)])
        a (snap-step r0 min-v max-v step)
        b (snap-step r1 min-v max-v step)]
    [(clean-num (min a b)) (clean-num (max a b))]))

(defn- normalize-value
  [mode raw min-v max-v step]
  (if (= :range mode)
    (normalize-range raw min-v max-v step)
    (clean-num (snap-step (or raw min-v) min-v max-v step))))

(defn init-state
  "Constructs initial single or range slider state from props."
  [props]
  (let [lo (double (or (:slider/min props) 0))
        hi (double (max lo (or (:slider/max props) 100)))
        step (let [s (or (:slider/step props) 1)] (if (pos? s) (double s) 1.0))
        ext (if (contains? props :slider/value)
              (:slider/value props)
              (:slider/default-value props))
        mode (if (or (= :range (:slider/mode props)) (sequential? ext))
               :range :single)
        val (normalize-value mode ext lo hi step)]
    {:slider/id (or (:slider/id props) "cc-slider")
     :slider/mode mode
     :slider/min (clean-num lo)
     :slider/max (clean-num hi)
     :slider/step (clean-num step)
     :slider/value val
     :slider/active-thumb nil
     :slider/last-external (:slider/value props)}))

(defn set-thumb
  "Updates thumb idx (0 for single/low, 1 for high) without crossing peers."
  [state idx raw-val]
  (let [{:slider/keys [mode min max step value]} state]
    (if (= :range mode)
      (let [[lo hi] value
            t-idx (if (zero? (long (or idx 0))) 0 1)
            nxt (if (zero? t-idx)
                  [(clean-num (snap-step raw-val min hi step)) hi]
                  [lo (clean-num (snap-step raw-val lo max step))])]
        (assoc state :slider/value nxt))
      (assoc state :slider/value
             (clean-num (snap-step raw-val min max step))))))

(defn nearest-thumb
  "Returns thumb index (0 or 1) closest to target-val in range mode."
  [state target-val]
  (if (= :range (:slider/mode state))
    (let [[lo hi] (:slider/value state)
          d0 (Math/abs (- (double target-val) (double lo)))
          d1 (Math/abs (- (double target-val) (double hi)))]
      (if (<= d0 d1) 0 1))
    0))

(defn reconcile-external
  "Syncs external :slider/value updates into state."
  [state ext-val]
  (if (= ext-val (:slider/last-external state))
    state
    (let [{:slider/keys [mode min max step]} state
          nxt (normalize-value mode ext-val min max step)]
      (assoc state :slider/value nxt :slider/last-external ext-val))))

(defn- key-target
  [cur lo hi step large-step key-name]
  (case key-name
    ("ArrowRight" "ArrowUp") (+ cur step)
    ("ArrowLeft" "ArrowDown") (- cur step)
    "PageUp" (+ cur large-step)
    "PageDown" (- cur large-step)
    "Home" lo
    "End" hi
    nil))

(defn on-key-down
  "Pure keyboard transition for thumb idx returning {:state :prevent-default?}."
  ([state idx key-name]
   (on-key-down state idx key-name nil))
  ([state idx key-name large-step]
   (let [{:slider/keys [mode min max step value]} state
         lstep (double (or large-step (* 10.0 (double step))))
         t-idx (if (= :range mode) (if (zero? (long (or idx 0))) 0 1) 0)
         cur (if (= :range mode) (nth value t-idx) value)
         lo (if (and (= :range mode) (= 1 t-idx)) (first value) min)
         hi (if (and (= :range mode) (zero? t-idx)) (second value) max)
         tgt (key-target cur lo hi step lstep key-name)]
     (if (some? tgt)
       {:state (set-thumb state t-idx tgt) :prevent-default? true}
       {:state state :prevent-default? false}))))

(defn range-pcts
  "Returns [start-pct width-pct] for active filled track bar."
  [state]
  (let [{:slider/keys [mode min max value]} state]
    (if (= :range mode)
      (let [p0 (percent (first value) min max)
            p1 (percent (second value) min max)]
        [p0 (clojure.core/max 0.0 (- p1 p0))])
      [0.0 (percent value min max)])))

(defn- thumb-label
  [mode t-idx props]
  (if (= :range mode)
    (str (or (:slider/aria-label props) (:slider/label props) "Range")
         (if (zero? t-idx) " minimum" " maximum"))
    (or (:slider/aria-label props) (:slider/label props) "Slider")))

(defn build-thumb-attrs
  "Builds WAI-ARIA role='slider' attribute map for thumb idx."
  [state idx props]
  (let [{:slider/keys [id mode min max value]} state
        t-idx (if (= :range mode) (if (zero? (long (or idx 0))) 0 1) 0)
        cur (if (= :range mode) (nth value t-idx) value)
        vmin (if (and (= :range mode) (= 1 t-idx)) (first value) min)
        vmax (if (and (= :range mode) (zero? t-idx)) (second value) max)
        fmt (:slider/format-value props)
        dis? (boolean (:slider/disabled? props))]
    (cond-> {:id (str id "-thumb-" t-idx) :role "slider"
             :tab-index (if dis? -1 0)
             :aria-valuemin vmin :aria-valuemax vmax :aria-valuenow cur
             :aria-label (thumb-label mode t-idx props)
             :data-thumb (str t-idx)
             :data-state (if dis? "disabled" "idle")}
      fmt (assoc :aria-valuetext (str (fmt cur)))
      dis? (assoc :aria-disabled "true" :data-disabled "true"))))

(defn valid-state?
  "Validates a state map against SliderState."
  [state]
  (m/validate SliderState state))
