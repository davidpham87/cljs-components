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
   [:split/desktop-mode DesktopMode]])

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

(defn init-state
  "Constructs initial isolated split-view state from props."
  [props]
  (let [raw-id (or (:split/id props)
                   (str (slug-id (or (:split/left-label props) "left"))
                        "-"
                        (slug-id (or (:split/right-label props) "right"))))
        ratio (if (#{:1-1 :2-1 :1-2 :1-3} (:split/ratio props))
                (:split/ratio props)
                :1-2)
        tab (if (#{:left :right} (:split/default-mobile-tab props))
              (:split/default-mobile-tab props)
              :left)
        mode (if (#{:split :left :right} (:split/default-desktop-mode props))
               (:split/default-desktop-mode props)
               :split)]
    {:split/id raw-id
     :split/ratio ratio
     :split/mobile-tab tab
     :split/desktop-mode mode}))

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

(defn reconcile-props
  "Overlays explicit controlled :split/* props onto state."
  [state props]
  (cond-> state
    (contains? props :split/ratio)
    (set-ratio (:split/ratio props))
    (contains? props :split/desktop-mode)
    (set-desktop-mode (:split/desktop-mode props))
    (contains? props :split/mobile-tab)
    (set-mobile-tab (:split/mobile-tab props))))

(defn mobile-tab-key-intent
  "Maps keyboard key name on a mobile split tab to next side or nil."
  [current-side key-name]
  (case key-name
    "Home" :left
    "End" :right
    "ArrowLeft" (if (= current-side :left) :right :left)
    "ArrowRight" (if (= current-side :left) :right :left)
    nil))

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
