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
  [slots items {:keys [start-idx end-idx]} rh render-row key-fn]
  (let [total (count items)
        slice (subvec items start-idx end-idx)]
    (doall
     (map-indexed
      (fn [offset item]
        (let [idx (+ start-idx offset)
              rk (if key-fn (key-fn item idx) idx)]
          ^{:key (str rk)}
          [:div (merge (style/slot-attrs slots :row)
                       (vl/build-row-attrs idx total rh))
           (render-row item idx)]))
      slice))))

(defn- render-viewport-list
  [slots items {:keys [top-pad bottom-pad] :as win} rh s-attr
   {:virtual-list/keys [render-row key-fn] :as props}]
  (let [row-fn (or render-row (fn [x _] (str x)))]
    [:div (merge (style/slot-attrs slots :inner s-attr)
                 (vl/build-list-attrs props))
     [:div (style/slot-attrs slots :spacer-top nil
                             {:style {:height (str top-pad "px")}})]
     (render-rows slots items win rh row-fn key-fn)
     [:div (style/slot-attrs slots :spacer-bottom nil
                             {:style {:height (str bottom-pad "px")}})]]))

(defn- render-body
  [items win scroll-atom viewport-ref listener-atom
   {:virtual-list/keys [height row-height] vl-empty :virtual-list/empty
    :as props}]
  (let [slots (style/resolve-slots props :virtual-list win)
        vh (max 1 (long (or height 360)))
        rh (max 1 (long (or row-height 36)))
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
       [:div (style/slot-attrs slots :empty s-attr) (or vl-empty "No items")]
       [render-viewport-list slots items win rh s-attr props])]))

(defn virtual-list
  "Renders a windowed virtual list supporting 100k+ fixed-height rows."
  [{:virtual-list/keys [items row-height height overscan] :as props}]
  (r/with-let [scroll-atom (r/atom 0)
               viewport-ref (atom nil)
               listener-atom (atom nil)]
    (let [item-vec (vec (or items []))
          win (vl/compute-window
               {:total-count (count item-vec)
                :row-height row-height
                :viewport-height height
                :scroll-top @scroll-atom
                :overscan overscan})]
      (render-body item-vec win scroll-atom viewport-ref listener-atom props))
    (finally (attach-passive-scroll! nil scroll-atom listener-atom))))
