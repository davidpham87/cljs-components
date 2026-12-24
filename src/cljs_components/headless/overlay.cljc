(ns cljs-components.headless.overlay
  "Pure .cljc state machine and ARIA builders for fullscreen stage overlay."
  (:require [malli.core :as m]))

(def StageMode
  "Supported stage presentation modes."
  [:enum :normal :theater :fullscreen])

(def OverlayState
  "Open Malli schema for isolated fullscreen-overlay state."
  [:map {:closed false}
   [:overlay/id :string]
   [:overlay/stage-mode StageMode]
   [:overlay/controls-open? :boolean]
   [:overlay/paused? :boolean]])

(defn drawer-id
  "Deterministic DOM id for the overlay controls drawer."
  [overlay-id]
  (str overlay-id "-controls-drawer"))

(defn init-state
  "Constructs initial overlay state from props."
  [{:overlay/keys [id stage-mode controls-open? paused?]}]
  (let [mode (if (#{:normal :theater :fullscreen} stage-mode)
               stage-mode
               :normal)]
    {:overlay/id (or id "cc-overlay")
     :overlay/stage-mode mode
     :overlay/controls-open? (boolean controls-open?)
     :overlay/paused? (boolean paused?)}))

(defn set-stage-mode
  "Transitions stage mode (:normal, :theater, or :fullscreen)."
  [state mode]
  (if (#{:normal :theater :fullscreen} mode)
    (let [s1 (assoc state :overlay/stage-mode mode)]
      (if (= :normal mode)
        (assoc s1 :overlay/controls-open? false)
        s1))
    state))

(defn toggle-controls
  "Toggles visibility of the floating controls drawer."
  [state]
  (update state :overlay/controls-open? not))

(defn set-controls-open
  "Sets floating controls drawer visibility explicitly."
  [state open?]
  (assoc state :overlay/controls-open? (boolean open?)))

(defn toggle-paused
  "Toggles paused flag."
  [state]
  (update state :overlay/paused? not))

(defn adjacent-item-id
  "Returns wrapped adjacent item :id from items given current id and delta."
  [items cur-id delta]
  (let [n (count items)]
    (when (pos? n)
      (let [idx (or (first (keep-indexed
                            (fn [i {:item/keys [id]}]
                              (when (= id cur-id) i))
                            items))
                    0)
            {:item/keys [id]} (nth items (mod (+ idx delta) n))]
        id))))

(defn build-prev-next-ids
  "Returns {:prev-id :next-id} when items has 2+ entries, else nil."
  [items cur-id]
  (when (> (count items) 1)
    {:prev-id (adjacent-item-id items cur-id -1)
     :next-id (adjacent-item-id items cur-id 1)}))

(defn build-controls-trigger-attrs
  "Builds ARIA attrs for the overlay Controls drawer toggle button."
  [{:overlay/keys [id controls-open?]}]
  (let [open? (boolean controls-open?)]
    {:type "button"
     :aria-expanded open?
     :aria-controls (drawer-id id)
     :data-state (if open? "open" "closed")}))

(defn build-pause-btn-attrs
  "Builds ARIA attrs for the overlay pause/resume toggle button."
  [{:overlay/keys [paused?]}]
  (let [p? (boolean paused?)]
    {:type "button"
     :aria-pressed p?
     :aria-label (if p? "Resume" "Pause")}))

(defn valid-state?
  "Validates state against OverlayState."
  [state]
  (m/validate OverlayState state))
