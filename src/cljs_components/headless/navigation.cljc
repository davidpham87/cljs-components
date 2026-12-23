(ns cljs-components.headless.navigation
  "Pure .cljc navigation state machine and ARIA builders (router-agnostic)."
  (:require [malli.core :as m]))

(def NavState
  "Open Malli schema for isolated navigation / drawer state."
  [:map {:closed false}
   [:nav/id :string]
   [:nav/active-id :any]
   [:nav/drawer-open? :boolean]])

(defn drawer-id
  "Deterministic DOM id for a navigation drawer dialog."
  [nav-id]
  (str nav-id "-drawer"))

(defn init-state
  "Constructs initial navigation state from props."
  [props]
  {:nav/id (or (:nav/id props) "cc-nav")
   :nav/active-id (:nav/active-id props)
   :nav/drawer-open? (boolean (:nav/drawer-open? props))})

(defn select-item
  "Updates active item id and closes any open navigation drawer."
  [state item-id]
  (assoc state
         :nav/active-id item-id
         :nav/drawer-open? false))

(defn toggle-drawer
  "Flips drawer open state."
  [state]
  (update state :nav/drawer-open? not))

(defn set-drawer-open
  "Sets drawer open state explicitly."
  [state open?]
  (assoc state :nav/drawer-open? (boolean open?)))

(defn build-nav-link-attrs
  "Builds anchor or button nav attributes using aria-current=page."
  [item active-id]
  (let [id (:nav/id item)
        active? (= id active-id)
        href (:nav/href item)
        dis? (boolean (:nav/disabled? item))]
    (if href
      (cond-> {:data-state (if active? "active" "inactive")}
        (not dis?) (assoc :href href)
        dis? (assoc :role "link" :aria-disabled "true" :tab-index -1)
        active? (assoc :aria-current "page"))
      (cond-> {:type "button"
               :disabled dis?
               :data-state (if active? "active" "inactive")}
        active? (assoc :aria-current "page")))))

(defn build-menu-trigger-attrs
  "Builds ARIA attributes for a button that opens/toggles a nav drawer."
  [state props]
  (let [open? (boolean (:nav/drawer-open? state))
        lbl (or (:nav/menu-label props) "Navigation")]
    {:type "button"
     :aria-expanded open?
     :aria-controls (drawer-id (:nav/id state))
     :aria-label lbl
     :title lbl}))

(defn valid-state?
  "Validates a state map against NavState."
  [state]
  (m/validate NavState state))
