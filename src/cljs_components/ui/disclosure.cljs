(ns cljs-components.ui.disclosure
  "Lightweight inline disclosure widget (controlled or local state)."
  (:require [cljs-components.style.core :as style]
            [reagent.core :as r]))

(defn- disclosure-trigger
  [slots open? panel-id toggle!
   {:disclosure/keys [label open-label described-by]}]
  (let [lbl (or label "Show details")
        open-lbl (or open-label lbl)
        attrs (cond-> {:type "button"
                       :aria-expanded (boolean open?)
                       :aria-controls panel-id
                       :on-click toggle!}
                described-by (assoc :aria-describedby described-by))]
    [:button (style/slot-attrs slots :trigger
                               {:data-state (if open? "open" "closed")} attrs)
     [:span (style/slot-attrs slots :icon {:aria-hidden "true"})
      (if open? "▾" "▸")]
     (if open? open-lbl lbl)]))

(defn- render-disclosure
  [open? toggle! {:disclosure/keys [id keep-mounted?] :as props} children]
  (let [panel-id (str (or id "cc-disclosure") "-panel")
        keep? (boolean keep-mounted?)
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
  [{def-open? :disclosure/default-open? :keys [on-toggle] :as props} children]
  (r/with-let [open-atom (r/atom (boolean def-open?))]
    (render-disclosure @open-atom
                       #(let [nxt (swap! open-atom not)]
                          (when on-toggle (on-toggle nxt)))
                       props children)))

(defn disclosure
  "Renders an inline disclosure button + collapsible panel."
  [{open-prop :disclosure/open? :keys [on-toggle] :as props} & children]
  (if (contains? props :disclosure/open?)
    (let [open? (boolean open-prop)
          toggle! #(when on-toggle (on-toggle (not open?)))]
      (render-disclosure open? toggle! props children))
    [disclosure-local props children]))
