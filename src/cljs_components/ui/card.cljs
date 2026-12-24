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
  [st on-toggle {:card/keys [heading-level title] :as props} children]
  (let [slots (style/resolve-slots props :card st)
        s-state (h-card/build-slot-state st)
        heading-tag (or heading-level :h3)
        extras (apply dissoc props card-keys)
        trig-attrs (merge (style/slot-attrs slots :trigger s-state)
                          (h-card/build-trigger-attrs st props)
                          {:on-click on-toggle})
        panel-attrs (merge (style/slot-attrs slots :body s-state)
                           (h-card/build-panel-attrs st))
        icon-txt (if (:card/expanded? st) "v" ">")]
    [:section (style/slot-attrs slots :root s-state extras)
     [heading-tag (style/slot-attrs slots :heading)
      [:button trig-attrs
       [:span title]
       [:span (style/slot-attrs slots :icon {:aria-hidden "true"}) icon-txt]]]
     (into [:div panel-attrs] children)]))

(defn- collapsible-reframe
  [rf-id props children]
  (r/with-let [_ (rf/dispatch-sync [::rf-card/init rf-id props])]
    (let [st (or @(rf/subscribe [::rf-card/state rf-id])
                 (h-card/init-state props))
          on-t #(do (rf/dispatch-sync [::rf-card/toggle rf-id props])
                    (when-let [f (:on-toggle props)]
                      (f (not (:card/expanded? st)))))]
      (render-collapsible-body st on-t props children))
    (finally (rf/dispatch [::rf-card/dispose rf-id]))))

(defn collapsible-card
  "Renders a collapsible card in Controlled, local, or Re-frame (:rf/id) mode."
  [props & children]
  (cond
    (:rf/id props)
    [collapsible-reframe (:rf/id props) props children]

    (contains? props :card/expanded?)
    (let [st (assoc (h-card/init-state props)
                    :card/expanded? (boolean (:card/expanded? props)))
          on-t #(when-let [f (:on-toggle props)]
                  (f (not (:card/expanded? st))))]
      (render-collapsible-body st on-t props children))

    :else
    (r/with-let [st-atom (r/atom (h-card/init-state props))]
      (let [on-t #(let [nxt (swap! st-atom h-card/toggle)]
                    (when-let [f (:on-toggle props)]
                      (f (:card/expanded? nxt))))]
        (render-collapsible-body @st-atom on-t props children)))))
