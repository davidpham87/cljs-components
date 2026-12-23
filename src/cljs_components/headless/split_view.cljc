(ns cljs-components.headless.split-view
  "Pure .cljc state machine, keyboard intents, and ARIA for split-view."
  (:require [clojure.string :as str]
            [malli.core :as m]))

(def SplitRatio
  "Supported desktop split-view pane ratios."
  [:enum :1-1 :2-1 :1-2 :1-3])

(def MobileTab
  "Active mobile tab side."
  [:enum :left :right])

(def DesktopMode
  "Desktop split-view layout mode."
  [:enum :split :left :right])

(def SplitState
  "Open Malli schema for isolated split-view instance state."
  [:map {:closed false}
   [:split/id :string]
   [:split/ratio SplitRatio]
   [:split/mobile-tab MobileTab]
   [:split/desktop-mode DesktopMode]
   [:split/pct {:optional true} number?]
   [:split/min-pct {:optional true} number?]
   [:split/max-pct {:optional true} number?]])

(def ^:private ratio-pcts
  {:1-1 50 :1-2 33 :2-1 67 :1-3 25})

(defn ratio->pct
  "Maps a split ratio keyword to its default integer left-pane percentage."
  [ratio]
  (get ratio-pcts ratio 33))

(defn clamp-pct
  "Clamps split percentage within [min-pct, max-pct] (defaults 20..80)."
  ([pct]
   (clamp-pct pct 20 80))
  ([pct min-pct max-pct]
   (let [lo (max 5 (min 95 (or min-pct 20)))
         hi (max lo (min 95 (or max-pct 80)))
         v (if (number? pct) pct 50)
         rounded #?(:clj (Math/round (double v))
                    :cljs (js/Math.round v))]
     (max lo (min hi rounded)))))

(defn- slug-id
  [s]
  (let [cleaned (-> (str s)
                    str/lower-case
                    (str/replace #"[^a-z0-9]+" "-")
                    (str/replace #"^-|-$" ""))]
    (if (str/blank? cleaned) "split" cleaned)))

(defn tab-id
  "Deterministic DOM id for a mobile split-view tab button."
  [id side]
  (str "split-tab-" id "-" (name side)))

(defn panel-id
  "Deterministic DOM id for a split-view pane panel."
  [id side]
  (str "split-panel-" id "-" (name side)))

(defn- resolve-split-id
  [props]
  (or (:split/id props)
      (str (slug-id (or (:split/left-label props) "left"))
           "-"
           (slug-id (or (:split/right-label props) "right")))))

(defn- initial-split-pct
  [props ratio lo hi]
  (clamp-pct (if (number? (:split/pct props))
               (:split/pct props)
               (ratio->pct ratio))
             lo hi))

(defn init-state
  "Constructs initial isolated split-view state from props."
  [props]
  (let [ratio (if (#{:1-1 :2-1 :1-2 :1-3} (:split/ratio props))
                (:split/ratio props) :1-2)
        tab (if (#{:left :right} (:split/default-mobile-tab props))
              (:split/default-mobile-tab props) :left)
        mode (if (#{:split :left :right} (:split/default-desktop-mode props))
               (:split/default-desktop-mode props) :split)
        lo (or (:split/min-pct props) 20)
        hi (or (:split/max-pct props) 80)]
    {:split/id (resolve-split-id props) :split/ratio ratio
     :split/mobile-tab tab :split/desktop-mode mode
     :split/min-pct lo :split/max-pct hi
     :split/pct (initial-split-pct props ratio lo hi)}))

(defn set-mobile-tab
  "Selects the active mobile tab side (:left or :right)."
  [state side]
  (if (#{:left :right} side)
    (assoc state :split/mobile-tab side)
    state))

(defn set-desktop-mode
  "Selects the desktop layout mode (:split, :left, or :right)."
  [state mode]
  (if (#{:split :left :right} mode)
    (assoc state :split/desktop-mode mode)
    state))

(defn set-ratio
  "Selects the desktop split pane ratio (:1-1, :2-1, :1-2, or :1-3)."
  [state ratio]
  (if (#{:1-1 :2-1 :1-2 :1-3} ratio)
    (assoc state :split/ratio ratio)
    state))

(defn set-pct
  "Updates left-pane percentage clamped to state min/max bounds."
  [state pct]
  (let [lo (or (:split/min-pct state) 20)
        hi (or (:split/max-pct state) 80)]
    (assoc state :split/pct (clamp-pct pct lo hi))))

(defn step-pct
  "Steps left-pane percentage by delta, clamped to state bounds."
  [state delta]
  (let [cur (or (:split/pct state) (ratio->pct (:split/ratio state)))]
    (set-pct state (+ cur delta))))

(defn reconcile-props
  "Overlays explicit controlled :split/* props onto state."
  [state props]
  (let [s1 (cond-> state
             (contains? props :split/ratio)
             (set-ratio (:split/ratio props))
             (contains? props :split/desktop-mode)
             (set-desktop-mode (:split/desktop-mode props))
             (contains? props :split/mobile-tab)
             (set-mobile-tab (:split/mobile-tab props))
             (contains? props :split/min-pct)
             (assoc :split/min-pct (or (:split/min-pct props) 20))
             (contains? props :split/max-pct)
             (assoc :split/max-pct (or (:split/max-pct props) 80)))]
    (if (contains? props :split/pct)
      (set-pct s1 (:split/pct props))
      s1)))

(defn mobile-tab-key-intent
  "Maps keyboard key name on a mobile split tab to next side or nil."
  [current-side key-name]
  (case key-name
    "Home" :left
    "End" :right
    "ArrowLeft" (if (= current-side :left) :right :left)
    "ArrowRight" (if (= current-side :left) :right :left)
    nil))

(defn handle-key-intent
  "Maps separator keyboard event to updated state or nil if unhandled."
  ([state key-name]
   (handle-key-intent state key-name false))
  ([state key-name shift?]
   (let [step (if shift? 10 5)
         lo (or (:split/min-pct state) 20)
         hi (or (:split/max-pct state) 80)]
     (case key-name
       "ArrowLeft" (step-pct state (- step))
       "ArrowRight" (step-pct state step)
       "Home" (set-pct state lo)
       "End" (set-pct state hi)
       "Enter" (set-pct state (ratio->pct (:split/ratio state)))
       nil))))

(defn build-handle-attrs
  "Builds ARIA separator attributes for the resizable splitter handle."
  [state props]
  (let [pct (or (:split/pct state) (ratio->pct (:split/ratio state)))
        lo (or (:split/min-pct state) 20)
        hi (or (:split/max-pct state) 80)]
    {:role "separator"
     :tab-index 0
     :aria-orientation "vertical"
     :aria-valuenow pct
     :aria-valuemin lo
     :aria-valuemax hi
     :aria-label (or (:split/handle-label props) "Resize panes")
     :data-desktop-mode (name (:split/desktop-mode state))}))

(defn build-mobile-tab-attrs
  "Builds APG tab attributes for a mobile split-view tab (no aria-controls)."
  [state side]
  (let [active? (= (:split/mobile-tab state) side)]
    {:id (tab-id (:split/id state) side)
     :type "button"
     :role "tab"
     :aria-selected active?
     :tab-index (if active? 0 -1)
     :data-side (name side)}))

(defn build-mode-btn-attrs
  "Builds toggle button attributes for desktop split-view mode controls."
  [state mode]
  (let [active? (= (:split/desktop-mode state) mode)]
    {:type "button"
     :aria-pressed active?
     :data-mode (name mode)}))

(defn build-pane-attrs
  "Builds tabpanel attributes for a split-view pane."
  [state side]
  {:id (panel-id (:split/id state) side)
   :role "tabpanel"
   :aria-labelledby (tab-id (:split/id state) side)
   :data-side (name side)
   :data-mobile-active (if (= (:split/mobile-tab state) side) "true" "false")
   :data-desktop-mode (name (:split/desktop-mode state))})

(defn valid-state?
  "Validates a state map against SplitState."
  [state]
  (m/validate SplitState state))
