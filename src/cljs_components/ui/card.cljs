(ns cljs-components.ui.card
  "Thin Reagent adapters for card and accessible collapsible-card."
  (:require [cljs-components.headless.card :as h-card]
            [cljs-components.rf.card :as rf-card]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(def ^:private card-keys
  [:card/id :card/title :card/default-expanded? :card/expanded?
   :card/disabled? :card/heading-level :on-toggle :rf/id
   :skin :slots :slot-mode :class])

(defn card
  "Renders a static surface card container."
  [props & children]
  (let [p (or props {})
        slots (style/resolve-slots p :card {})
        clean (dissoc p :skin :slots :slot-mode :class)]
    (into [:div (style/slot-attrs slots :root {:data-state "idle"} clean)]
          children)))

(defn- render-collapsible-body
  [{:card/keys [expanded?] :as st} on-toggle
   {:card/keys [heading-level title] :as props} children]
  (let [slots (style/resolve-slots props :card st)
        s-state (h-card/build-slot-state st)
        heading-tag (or heading-level :h3)
        extras (apply dissoc props card-keys)
        trig-attrs (merge (style/slot-attrs slots :trigger s-state)
                          (h-card/build-trigger-attrs st props)
                          {:on-click on-toggle})
        panel-attrs (merge (style/slot-attrs slots :body s-state)
                           (h-card/build-panel-attrs st))
        icon-txt (if expanded? "v" ">")]
    [:section (style/slot-attrs slots :root s-state extras)
     [heading-tag (style/slot-attrs slots :heading)
      [:button trig-attrs
       [:span title]
       [:span (style/slot-attrs slots :icon {:aria-hidden "true"}) icon-txt]]]
     (into [:div panel-attrs] children)]))

(defn- collapsible-reframe
  [rf-id {:keys [on-toggle] :as props} children]
  (r/with-let [_ (rf/dispatch-sync [::rf-card/init rf-id props])]
    (let [{:card/keys [expanded?] :as st}
          (or @(rf/subscribe [::rf-card/state rf-id])
              (h-card/init-state props))
          on-t #(do (rf/dispatch-sync [::rf-card/toggle rf-id props])
                    (when on-toggle (on-toggle (not expanded?))))]
      (render-collapsible-body st on-t props children))
    (finally (rf/dispatch [::rf-card/dispose rf-id]))))

(defn collapsible-card
  "Renders a collapsible card in Controlled, local, or Re-frame (:rf/id) mode."
  [{rf-id :rf/id :keys [on-toggle] :card/keys [expanded?] :as props} & children]
  (cond
    rf-id
    [collapsible-reframe rf-id props children]

    (contains? props :card/expanded?)
    (let [st (assoc (h-card/init-state props)
                    :card/expanded? (boolean expanded?))
          on-t #(when on-toggle (on-toggle (not expanded?)))]
      (render-collapsible-body st on-t props children))

    :else
    (r/with-let [st-atom (r/atom (h-card/init-state props))]
      (let [on-t #(let [{:card/keys [expanded?] :as nxt}
                        (swap! st-atom h-card/toggle)]
                    (when on-toggle (on-toggle expanded?)))]
        (render-collapsible-body @st-atom on-t props children)))))
