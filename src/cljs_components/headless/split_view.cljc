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
  [{:split/keys [id left-label right-label]}]
  (or id
      (str (slug-id (or left-label "left"))
           "-"
           (slug-id (or right-label "right")))))

(defn- initial-split-pct
  [{:split/keys [pct]} ratio lo hi]
  (clamp-pct (if (number? pct) pct (ratio->pct ratio)) lo hi))

(defn init-state
  "Constructs initial isolated split-view state from props."
  [{:split/keys [ratio default-mobile-tab default-desktop-mode min-pct max-pct]
    :as props}]
  (let [r (if (#{:1-1 :2-1 :1-2 :1-3} ratio) ratio :1-2)
        tab (if (#{:left :right} default-mobile-tab) default-mobile-tab :left)
        mode (if (#{:split :left :right} default-desktop-mode)
               default-desktop-mode :split)
        lo (or min-pct 20)
        hi (or max-pct 80)]
    {:split/id (resolve-split-id props) :split/ratio r
     :split/mobile-tab tab :split/desktop-mode mode
     :split/min-pct lo :split/max-pct hi
     :split/pct (initial-split-pct props r lo hi)}))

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
  [{:split/keys [min-pct max-pct] :as state} pct]
  (assoc state :split/pct (clamp-pct pct (or min-pct 20) (or max-pct 80))))

(defn step-pct
  "Steps left-pane percentage by delta, clamped to state bounds."
  [{:split/keys [pct ratio] :as state} delta]
  (set-pct state (+ (or pct (ratio->pct ratio)) delta)))

(defn reconcile-props
  "Overlays explicit controlled :split/* props onto state."
  [state
   {:split/keys [ratio desktop-mode mobile-tab min-pct max-pct pct] :as props}]
  (let [s1 (cond-> state
             (contains? props :split/ratio) (set-ratio ratio)
             (contains? props :split/desktop-mode)
             (set-desktop-mode desktop-mode)
             (contains? props :split/mobile-tab) (set-mobile-tab mobile-tab)
             (contains? props :split/min-pct)
             (assoc :split/min-pct (or min-pct 20))
             (contains? props :split/max-pct)
             (assoc :split/max-pct (or max-pct 80)))]
    (if (contains? props :split/pct)
      (set-pct s1 pct)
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
  ([{:split/keys [min-pct max-pct ratio] :as state} key-name shift?]
   (let [step (if shift? 10 5)]
     (case key-name
       "ArrowLeft" (step-pct state (- step))
       "ArrowRight" (step-pct state step)
       "Home" (set-pct state (or min-pct 20))
       "End" (set-pct state (or max-pct 80))
       "Enter" (set-pct state (ratio->pct ratio))
       nil))))

(defn build-handle-attrs
  "Builds ARIA separator attributes for the resizable splitter handle."
  [{:split/keys [pct ratio min-pct max-pct desktop-mode]}
   {:split/keys [handle-label]}]
  {:role "separator"
   :tab-index 0
   :aria-orientation "vertical"
   :aria-valuenow (or pct (ratio->pct ratio))
   :aria-valuemin (or min-pct 20)
   :aria-valuemax (or max-pct 80)
   :aria-label (or handle-label "Resize panes")
   :data-desktop-mode (name desktop-mode)})

(defn build-mobile-tab-attrs
  "Builds APG tab attributes for a mobile split-view tab (no aria-controls)."
  [{:split/keys [id mobile-tab]} side]
  (let [active? (= mobile-tab side)]
    {:id (tab-id id side)
     :type "button"
     :role "tab"
     :aria-selected active?
     :tab-index (if active? 0 -1)
     :data-side (name side)}))

(defn build-mode-btn-attrs
  "Builds toggle button attributes for desktop split-view mode controls."
  [{:split/keys [desktop-mode]} mode]
  {:type "button"
   :aria-pressed (= desktop-mode mode)
   :data-mode (name mode)})

(defn build-pane-attrs
  "Builds tabpanel attributes for a split-view pane."
  [{:split/keys [id mobile-tab desktop-mode]} side]
  {:id (panel-id id side)
   :role "tabpanel"
   :aria-labelledby (tab-id id side)
   :data-side (name side)
   :data-mobile-active (if (= mobile-tab side) "true" "false")
   :data-desktop-mode (name desktop-mode)})

(defn valid-state?
  "Validates a state map against SplitState."
  [state]
  (m/validate SplitState state))
