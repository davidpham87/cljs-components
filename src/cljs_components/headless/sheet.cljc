(ns cljs-components.headless.sheet
  "Pure .cljc side/bottom drawer sheet state machine and ARIA builders."
  (:require [cljs-components.headless.dialog :as dlg]
            [malli.core :as m]))

(def SheetSide
  "Supported drawer edge sides."
  [:enum :start :end :top :bottom])

(def SheetState
  "Open Malli schema for isolated sheet drawer state."
  [:map {:closed false}
   [:sheet/id :string]
   [:sheet/open? :boolean]
   [:sheet/side SheetSide]
   [:sheet/return-value :string]
   [:sheet/last-external :any]])

(def ^:private valid-sides
  #{:start :end :top :bottom})

(def ^:private valid-closedby
  #{:any :closerequest :none})

(defn title-id
  "Deterministic DOM id for the sheet heading."
  [id]
  (str id "-title"))

(defn desc-id
  "Deterministic DOM id for the sheet description."
  [id]
  (str id "-desc"))

(defn- normalize-side
  [side]
  (if (contains? valid-sides side) side :end))

(defn init-state
  "Constructs initial sheet state from open-map props."
  [{:sheet/keys [id open? default-open? side]}]
  {:sheet/id (or id "cc-sheet")
   :sheet/open? (boolean (or open? default-open?))
   :sheet/side (normalize-side side)
   :sheet/return-value ""
   :sheet/last-external open?})

(defn open-sheet
  "Transitions sheet state to open and clears stale return value."
  [state]
  (assoc state :sheet/open? true :sheet/return-value ""))

(defn close-sheet
  "Transitions sheet state to closed and stores return value string."
  ([state]
   (close-sheet state ""))
  ([state return-value]
   (assoc state
          :sheet/open? false
          :sheet/return-value (str (or return-value "")))))

(defn reconcile-external
  "Syncs controlled external :sheet/open? when it changes."
  [{:sheet/keys [last-external] :as state} ext-open?]
  (if (= ext-open? last-external)
    state
    (assoc state
           :sheet/open? (boolean ext-open?)
           :sheet/last-external ext-open?)))

(defn point-outside-rect?
  "Delegates outside-rect pointer check to headless.dialog."
  [x y rect]
  (dlg/point-outside-rect? x y rect))

(defn build-dialog-attrs
  "Builds native <dialog> attributes for a side/bottom sheet."
  [{:sheet/keys [id open? side]}
   {:sheet/keys [closedby title description aria-label] s-role :sheet/role}]
  (let [cb (or closedby :any)
        has-title? (some? title)]
    (cond-> {:id id
             :data-side (name (normalize-side side))
             :data-state (if open? "open" "closed")}
      s-role (assoc :role (name s-role))
      has-title? (assoc :aria-labelledby (title-id id))
      (and (not has-title?) aria-label) (assoc :aria-label aria-label)
      (some? description) (assoc :aria-describedby (desc-id id))
      (contains? valid-closedby cb) (assoc :closedby (name cb)))))

(defn valid-state?
  "Validates a state map against SheetState."
  [state]
  (m/validate SheetState state))
