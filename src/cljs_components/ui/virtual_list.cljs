(ns cljs-components.ui.virtual-list
  "Thin Reagent windowed virtual list with passive scroll listener."
  (:require [cljs-components.headless.virtual-list :as vl]
            [cljs-components.style.core :as style]
            [reagent.core :as r]))

(defn- attach-passive-scroll!
  [el scroll-atom listener-atom]
  (when-let [{:keys [prev-el prev-fn]} @listener-atom]
    (when prev-el (.removeEventListener ^js prev-el "scroll" prev-fn))
    (reset! listener-atom nil))
  (when el
    (let [on-scroll (fn [] (reset! scroll-atom (.-scrollTop ^js el)))]
      (.addEventListener ^js el "scroll" on-scroll #js {:passive true})
      (reset! listener-atom {:prev-el el :prev-fn on-scroll}))))

(defn- render-rows
  [slots items win rh render-row key-fn]
  (let [total (count items)
        slice (subvec items (:start-idx win) (:end-idx win))]
    (doall
     (map-indexed
      (fn [offset item]
        (let [idx (+ (:start-idx win) offset)
              rk (if key-fn (key-fn item idx) idx)]
          ^{:key (str rk)}
          [:div (merge (style/slot-attrs slots :row)
                       (vl/build-row-attrs idx total rh))
           (render-row item idx)]))
      slice))))

(defn- render-viewport-list
  [slots items win rh s-attr props]
  (let [render-row (or (:virtual-list/render-row props) (fn [x _] (str x)))]
    [:div (merge (style/slot-attrs slots :inner s-attr)
                 (vl/build-list-attrs props))
     [:div (style/slot-attrs slots :spacer-top nil
                             {:style {:height (str (:top-pad win) "px")}})]
     (render-rows slots items win rh render-row (:virtual-list/key-fn props))
     [:div (style/slot-attrs slots :spacer-bottom nil
                             {:style {:height
                                      (str (:bottom-pad win) "px")}})]]))

(defn- render-body
  [items win scroll-atom viewport-ref listener-atom props]
  (let [slots (style/resolve-slots props :virtual-list win)
        vh (max 1 (long (or (:virtual-list/height props) 360)))
        rh (max 1 (long (or (:virtual-list/row-height props) 36)))
        s-attr {:data-state (if (empty? items) "empty" "ready")}
        ref-fn (fn [el]
                 (when-not (identical? el @viewport-ref)
                   (reset! viewport-ref el)
                   (attach-passive-scroll! el scroll-atom listener-atom)))]
    [:div (style/slot-attrs slots :root s-attr
                            {:ref ref-fn
                             :style {:height (str vh "px")
                                     :overflowY "auto"}})
     (if (empty? items)
       [:div (style/slot-attrs slots :empty s-attr)
        (or (:virtual-list/empty props) "No items")]
       [render-viewport-list slots items win rh s-attr props])]))

(defn virtual-list
  "Renders a windowed virtual list supporting 100k+ fixed-height rows."
  [props]
  (r/with-let [scroll-atom (r/atom 0)
               viewport-ref (atom nil)
               listener-atom (atom nil)]
    (let [items (vec (or (:virtual-list/items props) []))
          win (vl/compute-window
               {:total-count (count items)
                :row-height (:virtual-list/row-height props)
                :viewport-height (:virtual-list/height props)
                :scroll-top @scroll-atom
                :overscan (:virtual-list/overscan props)})]
      (render-body items win scroll-atom viewport-ref listener-atom props))
    (finally (attach-passive-scroll! nil scroll-atom listener-atom))))
