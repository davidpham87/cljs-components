(ns cljs-components.ui.disclosure
  "Lightweight inline disclosure widget (controlled or local state)."
  (:require [cljs-components.style.core :as style]
            [reagent.core :as r]))

(defn- disclosure-trigger
  [slots open? panel-id toggle! props]
  (let [lbl (or (:disclosure/label props) "Show details")
        open-lbl (or (:disclosure/open-label props) lbl)
        desc-by (:disclosure/described-by props)
        attrs (cond-> {:type "button"
                       :aria-expanded (boolean open?)
                       :aria-controls panel-id
                       :on-click toggle!}
                desc-by (assoc :aria-describedby desc-by))]
    [:button (style/slot-attrs slots :trigger
                               {:data-state (if open? "open" "closed")} attrs)
     [:span (style/slot-attrs slots :icon {:aria-hidden "true"})
      (if open? "▾" "▸")]
     (if open? open-lbl lbl)]))

(defn- render-disclosure
  [open? toggle! props children]
  (let [panel-id (str (or (:disclosure/id props) "cc-disclosure") "-panel")
        keep? (boolean (:disclosure/keep-mounted? props))
        slots (style/resolve-slots props :disclosure {:open? open?})
        state-str (if open? "open" "closed")]
    [:div (style/slot-attrs slots :root {:data-state state-str})
     (disclosure-trigger slots open? panel-id toggle! props)
     (when (or open? keep?)
       (into [:div (style/slot-attrs
                    slots :panel {:data-state state-str}
                    (cond-> {:id panel-id}
                      (and keep? (not open?)) (assoc :hidden true)))]
             children))]))

(defn- disclosure-local
  [props children]
  (r/with-let [open-atom (r/atom (boolean (:disclosure/default-open? props)))]
    (render-disclosure @open-atom
                       #(let [nxt (swap! open-atom not)]
                          (when-let [f (:on-toggle props)] (f nxt)))
                       props children)))

(defn disclosure
  "Renders an inline disclosure button + collapsible panel."
  [props & children]
  (if (contains? props :disclosure/open?)
    (let [open? (boolean (:disclosure/open? props))
          toggle! #(when-let [f (:on-toggle props)] (f (not open?)))]
      (render-disclosure open? toggle! props children))
    [disclosure-local props children]))
