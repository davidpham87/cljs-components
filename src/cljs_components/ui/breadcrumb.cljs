(ns cljs-components.ui.breadcrumb
  "Thin Reagent adapter for accessible breadcrumb navigation."
  (:require [cljs-components.headless.breadcrumb :as bc]
            [cljs-components.style.core :as style]))

(defn- render-entry-node
  [slots item current? s-attr]
  (let [lbl (:item/label item)]
    (cond
      (:item/ellipsis? item)
      [:span (style/slot-attrs slots :ellipsis nil {:aria-hidden "true"}) lbl]
      current?
      [:span (merge (style/slot-attrs slots :current s-attr)
                    (bc/build-item-attrs true)) lbl]
      (:item/href item)
      [:a (style/slot-attrs slots :link s-attr
                            {:href (:item/href item)
                             :on-click (:item/on-click item)}) lbl]
      :else
      [:button (style/slot-attrs slots :link s-attr
                                 {:type "button"
                                  :on-click (:item/on-click item)}) lbl])))

(defn- render-entry
  [slots item current? sep show-sep?]
  (let [s-attr {:data-state (if current? "current" "idle")}]
    [:li (style/slot-attrs slots :item s-attr)
     (render-entry-node slots item current? s-attr)
     (when show-sep?
       [:span (merge (style/slot-attrs slots :separator)
                     (bc/build-separator-attrs)) sep])]))

(defn breadcrumb
  "Renders an accessible <nav aria-label='Breadcrumb'><ol>."
  [props]
  (let [slots (style/resolve-slots props :breadcrumb props)
        shown (bc/visible-items (:breadcrumb/items props)
                                (:breadcrumb/max-items props))
        sep (or (:breadcrumb/separator props) "/")
        last-idx (dec (count shown))]
    [:nav (merge (style/slot-attrs slots :root) (bc/build-nav-attrs props))
     [:ol (style/slot-attrs slots :list)
      (doall
       (map-indexed
        (fn [idx item]
          (with-meta
            (render-entry slots item (= idx last-idx) sep (< idx last-idx))
            {:key (str idx "-" (:item/label item))}))
        shown))]]))
