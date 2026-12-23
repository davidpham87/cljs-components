(ns cljs-components.ui.data-display
  "Thin Reagent adapter for semantic key-value description lists."
  (:require [cljs-components.style.core :as style]))

(def ^:private kv-keys
  [:kv/title :kv/items :kv/empty :skin :slots :slot-mode :class])

(defn key-value-list
  "Renders a semantic <dl>/<dt>/<dd> key-value list with optional :kv/empty."
  [props]
  (let [p (or props {})
        title (:kv/title p)
        items (vec (or (:kv/items p) []))
        slots (style/resolve-slots p :kv-list {})
        clean (apply dissoc p kv-keys)
        empty-node (:kv/empty p)]
    [:div (style/slot-attrs slots :root {:data-state "idle"} clean)
     (when title
       [:h3 (style/slot-attrs slots :title) title])
     (if (and (empty? items) (some? empty-node))
       [:div (style/slot-attrs slots :empty) empty-node]
       [:dl (style/slot-attrs slots :list)
        (for [[idx [k v]] (map-indexed vector items)]
          ^{:key (str idx "-" k)}
          [:div (style/slot-attrs slots :row)
           [:dt (style/slot-attrs slots :key) k]
           [:dd (style/slot-attrs slots :value) v]])])]))
