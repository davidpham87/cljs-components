(ns cljs-components.ui.scroll-area
  "Thin Reagent scroll area with 4 directional overflow shadow affordances."
  (:require [cljs-components.headless.scroll-area :as sa]
            [cljs-components.style.core :as style]
            [reagent.core :as r]))

(defn- read-metrics
  [^js el]
  (if el
    (sa/scroll-metrics {:scroll-top (.-scrollTop el)
                        :scroll-height (.-scrollHeight el)
                        :client-height (.-clientHeight el)
                        :scroll-left (.-scrollLeft el)
                        :scroll-width (.-scrollWidth el)
                        :client-width (.-clientWidth el)})
    (sa/init-metrics)))

(defn- shadow-div
  [slots slot-kw active?]
  [:div (style/slot-attrs slots slot-kw
                          {:data-state (if active? "visible" "hidden")}
                          {:aria-hidden "true"})])

(defn scroll-area
  "Renders a scrollable container with directional overflow shadow edges."
  [props & children]
  (r/with-let [metrics-atom (r/atom (sa/init-metrics))]
    (let [m @metrics-atom
          slots (style/resolve-slots props :scroll-area m)
          sync! (fn [el]
                  (let [nxt (read-metrics el)]
                    (when-not (= nxt @metrics-atom)
                      (reset! metrics-atom nxt))))]
      [:div (style/slot-attrs slots :root nil (sa/build-root-attrs m props))
       (shadow-div slots :shadow-top (:has-top? m))
       (shadow-div slots :shadow-bottom (:has-bottom? m))
       (shadow-div slots :shadow-start (:has-start? m))
       (shadow-div slots :shadow-end (:has-end? m))
       [:div (merge (style/slot-attrs slots :viewport nil
                                      (sa/build-viewport-attrs props))
                    {:ref #(when % (sync! %))
                     :on-scroll #(sync! (.-currentTarget %))})
        (into [:div (style/slot-attrs slots :content)] children)]])))
