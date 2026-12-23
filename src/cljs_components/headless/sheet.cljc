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
  [props]
  {:sheet/id (or (:sheet/id props) "cc-sheet")
   :sheet/open? (boolean (or (:sheet/open? props)
                             (:sheet/default-open? props)))
   :sheet/side (normalize-side (:sheet/side props))
   :sheet/return-value ""
   :sheet/last-external (:sheet/open? props)})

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
  [state ext-open?]
  (if (= ext-open? (:sheet/last-external state))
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
  [state props]
  (let [id (:sheet/id state)
        cb (or (:sheet/closedby props) :any)
        side (normalize-side (:sheet/side state))
        has-title? (some? (:sheet/title props))
        has-desc? (some? (:sheet/description props))]
    (cond-> {:id id
             :data-side (name side)
             :data-state (if (:sheet/open? state) "open" "closed")}
      (:sheet/role props) (assoc :role (name (:sheet/role props)))
      has-title? (assoc :aria-labelledby (title-id id))
      (and (not has-title?) (:sheet/aria-label props))
      (assoc :aria-label (:sheet/aria-label props))
      has-desc? (assoc :aria-describedby (desc-id id))
      (contains? valid-closedby cb) (assoc :closedby (name cb)))))

(defn valid-state?
  "Validates a state map against SheetState."
  [state]
  (m/validate SheetState state))
