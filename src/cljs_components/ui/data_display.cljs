(ns cljs-components.ui.data-display
  "Thin Reagent adapter for semantic key-value description lists."
  (:require [cljs-components.style.core :as style]))

(def ^:private kv-keys
  [:kv/title :kv/items :kv/empty :skin :slots :slot-mode :class])

(defn key-value-list
  "Renders a semantic <dl>/<dt>/<dd> key-value list with optional :kv/empty."
  [props]
  (let [{:kv/keys [title items] empty-node :kv/empty :as p} (or props {})
        item-vec (vec (or items []))
        slots (style/resolve-slots p :kv-list {})
        clean (apply dissoc p kv-keys)]
    [:div (style/slot-attrs slots :root {:data-state "idle"} clean)
     (when title
       [:h3 (style/slot-attrs slots :title) title])
     (if (and (empty? item-vec) (some? empty-node))
       [:div (style/slot-attrs slots :empty) empty-node]
       [:dl (style/slot-attrs slots :list)
        (for [[idx [k v]] (map-indexed vector item-vec)]
          ^{:key (str idx "-" k)}
          [:div (style/slot-attrs slots :row)
           [:dt (style/slot-attrs slots :key) k]
           [:dd (style/slot-attrs slots :value) v]])])]))
