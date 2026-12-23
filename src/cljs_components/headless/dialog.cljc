(ns cljs-components.headless.dialog
  "Pure .cljc state machine, geometry helper, and ARIA for native <dialog>."
  (:require [malli.core :as m]))

(def ClosedBy
  "Supported native dialog closedby dismissal policies."
  [:enum :any :closerequest :none])

(def DialogState
  "Open Malli schema for isolated modal dialog state."
  [:map {:closed false}
   [:dialog/id :string]
   [:dialog/open? :boolean]
   [:dialog/return-value :string]])

(defn title-id
  "Deterministic DOM id for a dialog heading."
  [id]
  (str id "-title"))

(defn desc-id
  "Deterministic DOM id for a dialog description."
  [id]
  (str id "-desc"))

(defn init-state
  "Constructs initial dialog state from props."
  [props]
  {:dialog/id (or (:dialog/id props) "cc-dialog")
   :dialog/open? (boolean (or (:dialog/open? props)
                              (:dialog/default-open? props)))
   :dialog/return-value ""})

(defn open-dialog
  "Transitions dialog state to open and clears any stale return value."
  [state]
  (assoc state
         :dialog/open? true
         :dialog/return-value ""))

(defn close-dialog
  "Transitions dialog state to closed and stores return value string."
  ([state]
   (close-dialog state ""))
  ([state return-value]
   (assoc state
          :dialog/open? false
          :dialog/return-value (str (or return-value "")))))

(defn build-dialog-attrs
  "Builds native <dialog> attributes; emits :role only when specified."
  [state props]
  (let [id (:dialog/id state)
        closedby (:dialog/closedby props)
        role (:dialog/role props)
        has-title? (some? (:dialog/title props))
        has-desc? (some? (:dialog/description props))]
    (cond-> {:id id
             :data-state (if (:dialog/open? state) "open" "closed")}
      role (assoc :role (name role))
      has-title? (assoc :aria-labelledby (title-id id))
      (and (not has-title?) (:dialog/aria-label props))
      (assoc :aria-label (:dialog/aria-label props))
      has-desc? (assoc :aria-describedby (desc-id id))
      (#{:any :closerequest :none} closedby)
      (assoc :closedby (name closedby)))))

(defn point-outside-rect?
  "Returns true when (x, y) lies strictly outside {:left :right :top :bottom}."
  [x y {:keys [left right top bottom]}]
  (boolean (or (< x left) (> x right) (< y top) (> y bottom))))

(defn valid-state?
  "Validates a state map against DialogState."
  [state]
  (m/validate DialogState state))
