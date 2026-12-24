(ns cljs-components.ui.breadcrumb
  "Thin Reagent adapter for accessible breadcrumb navigation."
  (:require [cljs-components.headless.breadcrumb :as bc]
            [cljs-components.style.core :as style]))

(defn- render-entry-node
  [slots {:item/keys [label ellipsis? href on-click]} current? s-attr]
  (cond
    ellipsis?
    [:span (style/slot-attrs slots :ellipsis nil {:aria-hidden "true"}) label]
    current?
    [:span (merge (style/slot-attrs slots :current s-attr)
                  (bc/build-item-attrs true)) label]
    href
    [:a (style/slot-attrs slots :link s-attr {:href href :on-click on-click})
     label]
    :else
    [:button (style/slot-attrs slots :link s-attr
                               {:type "button" :on-click on-click}) label]))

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
  [{:breadcrumb/keys [items max-items separator] :as props}]
  (let [slots (style/resolve-slots props :breadcrumb props)
        shown (bc/visible-items items max-items)
        sep (or separator "/")
        last-idx (dec (count shown))]
    [:nav (merge (style/slot-attrs slots :root) (bc/build-nav-attrs props))
     [:ol (style/slot-attrs slots :list)
      (doall
       (map-indexed
        (fn [idx {lbl :item/label :as item}]
          (with-meta
            (render-entry slots item (= idx last-idx) sep (< idx last-idx))
            {:key (str idx "-" lbl)}))
        shown))]]))
