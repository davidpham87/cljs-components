(ns cljs-components.ui.toolbar
  "Thin Reagent WAI-ARIA toolbar adapter composing headless.roving."
  (:require [cljs-components.headless.toolbar :as tb]
            [cljs-components.style.core :as style]
            [reagent.core :as r]))

(defn- focus-btn!
  [toolbar-id item-id]
  (when (and item-id (exists? js/document))
    (when-let [el (.getElementById js/document
                                   (tb/item-dom-id toolbar-id item-id))]
      (when (fn? (.-focus el)) (.focus el)))))

(defn- render-item
  [slots st {:item/keys [id disabled? label] :as item} on-action on-focus]
  (if (tb/separator? item)
    ^{:key (str "sep-" id)}
    [:div (style/slot-attrs slots :separator nil
                            (tb/build-item-attrs st item))]
    (let [dis? (boolean disabled?)]
      ^{:key (str id)}
      [:button (merge (style/slot-attrs slots :item nil
                                        (tb/build-item-attrs st item))
                      {:on-focus #(when-not dis? (on-focus id))
                       :on-click #(when (and (not dis?) on-action)
                                    (on-action id item))})
       label])))

(defn toolbar
  "Renders an accessible roving-focus toolbar."
  [props]
  (let [items (vec (or (:toolbar/items props) []))]
    (r/with-let [st-atom (r/atom (tb/init-state props))]
      (let [st @st-atom
            slots (style/resolve-slots props :toolbar st)
            on-focus #(swap! st-atom assoc :toolbar/active-id %)
            on-key (fn [^js e]
                     (let [res (tb/on-key-down @st-atom items (.-key e))]
                       (when (:prevent-default? res)
                         (.preventDefault e)
                         (reset! st-atom (:state res))
                         (focus-btn! (:toolbar/id st) (:focus-id res)))))]
        [:div (merge (style/slot-attrs slots :root nil
                                       (tb/build-toolbar-attrs st props))
                     {:on-key-down on-key})
         (map #(render-item slots st % (:on-action props) on-focus) items)]))))
