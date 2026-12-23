(ns cljs-components.ui.slider
  "Thin Reagent adapter for single and dual-thumb range WAI-ARIA slider."
  (:require [cljs-components.headless.slider :as sl]
            [cljs-components.rf.slider :as rf-sl]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- event->value
  [st track-el ^js e]
  (when track-el
    (let [^js rect (.getBoundingClientRect track-el)
          w (.-width rect)
          ratio (if (pos? w) (/ (- (.-clientX e) (.-left rect)) w) 0.0)]
      (sl/ratio->value ratio (:slider/min st) (:slider/max st)
                       (:slider/step st)))))

(defn- format-display
  [st props]
  (let [fmt (or (:slider/format-value props) str)
        v (:slider/value st)]
    (if (= :range (:slider/mode st))
      (str (fmt (first v)) " – " (fmt (second v)))
      (fmt v))))

(defn- render-marks
  [slots st props]
  (when-let [marks (seq (:slider/marks props))]
    [:div (style/slot-attrs slots :marks)
     (for [m marks]
       (let [mv (:mark/value m)
             pct (sl/percent mv (:slider/min st) (:slider/max st))]
         ^{:key (str mv)}
         [:span (style/slot-attrs slots :mark nil
                                  {:style {:left (str pct "%")}})
          (or (:mark/label m) (str mv))]))]))

(defn- render-thumb
  [slots st idx on-key on-drag-start props]
  (let [cur (if (= :range (:slider/mode st))
              (nth (:slider/value st) idx)
              (:slider/value st))
        pct (sl/percent cur (:slider/min st) (:slider/max st))
        s-attr {:data-state (if (:slider/disabled? props) "disabled" "idle")}
        attrs (merge (style/slot-attrs slots :thumb s-attr)
                     (sl/build-thumb-attrs st idx props)
                     {:style {:left (str pct "%")}
                      :on-key-down #(on-key idx %)
                      :on-pointer-down #(on-drag-start idx %)})]
    ^{:key (str "t-" idx)}
    [:span attrs]))

(defn- pointer-handlers
  [st drag-atom track-ref on-set props]
  {:on-pointer-down (fn [^js e]
                      (when-not (:slider/disabled? props)
                        (when-let [v (event->value st @track-ref e)]
                          (let [idx (sl/nearest-thumb st v)]
                            (reset! drag-atom idx)
                            (on-set idx v)))))
   :on-pointer-move (fn [^js e]
                      (when-let [idx @drag-atom]
                        (when-let [v (event->value st @track-ref e)]
                          (on-set idx v))))
   :on-pointer-up #(reset! drag-atom nil)
   :on-pointer-cancel #(reset! drag-atom nil)})

(defn- make-thumb-drag-fn
  [drag-atom dis?]
  (fn [idx ^js e]
    (when-not dis?
      (.stopPropagation e)
      (reset! drag-atom idx)
      (when (.-setPointerCapture (.-currentTarget e))
        (.setPointerCapture (.-currentTarget e) (.-pointerId e))))))

(defn- render-body
  [st drag-atom track-ref on-set on-key props]
  (let [slots (style/resolve-slots props :slider st)
        [start-p width-p] (sl/range-pcts st)
        thumbs (if (= :range (:slider/mode st)) [0 1] [0])
        dis? (boolean (:slider/disabled? props))
        s-attr {:data-state (if dis? "disabled" "idle")}
        on-ds (make-thumb-drag-fn drag-atom dis?)]
    [:div (style/slot-attrs slots :root s-attr)
     (when-let [lbl (:slider/label props)]
       [:div (style/slot-attrs slots :label) lbl
        [:span (style/slot-attrs slots :value) (format-display st props)]])
     [:div (merge (style/slot-attrs slots :track s-attr)
                  (pointer-handlers st drag-atom track-ref on-set props)
                  {:ref #(reset! track-ref %)})
      [:div (style/slot-attrs slots :range s-attr
                              {:style {:left (str start-p "%")
                                       :width (str width-p "%")}})]
      (doall (map #(render-thumb slots st % on-key on-ds props) thumbs))]
     (render-marks slots st props)]))

(defn- slider-reframe
  [rf-id props]
  (r/with-let [drag-atom (atom nil)
               track-ref (atom nil)
               _ (rf/dispatch-sync [::rf-sl/init rf-id props])]
    (when (contains? props :slider/value)
      (rf/dispatch-sync [::rf-sl/reconcile rf-id (:slider/value props) props]))
    (let [st (or @(rf/subscribe [::rf-sl/state rf-id]) (sl/init-state props))
          on-set #(rf/dispatch-sync [::rf-sl/set-thumb rf-id %1 %2 props])
          on-key (fn [idx ^js e]
                   (let [res (sl/on-key-down st idx (.-key e)
                                             (:slider/large-step props))]
                     (when (:prevent-default? res)
                       (.preventDefault e)
                       (rf/dispatch-sync [::rf-sl/key-down rf-id idx
                                          (.-key e) props]))))]
      (render-body st drag-atom track-ref on-set on-key props))
    (finally (rf/dispatch [::rf-sl/dispose rf-id]))))

(defn- local-slider-key!
  [st-atom props idx ^js e]
  (let [res (sl/on-key-down @st-atom idx (.-key e) (:slider/large-step props))]
    (when (:prevent-default? res)
      (.preventDefault e)
      (reset! st-atom (:state res))
      (when-let [f (:on-change props)]
        (f (:slider/value (:state res)))))))

(defn- slider-local
  [props]
  (r/with-let [st-atom (r/atom (sl/init-state props))
               drag-atom (atom nil)
               track-ref (atom nil)]
    (when (contains? props :slider/value)
      (let [cur @st-atom
            nxt (sl/reconcile-external cur (:slider/value props))]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (let [on-set (fn [idx v]
                   (let [nxt (swap! st-atom sl/set-thumb idx v)]
                     (when-let [f (:on-change props)]
                       (f (:slider/value nxt)))))
          on-key #(local-slider-key! st-atom props %1 %2)]
      (render-body @st-atom drag-atom track-ref on-set on-key props))))

(defn slider
  "Renders an accessible single or range slider (Controlled or Re-frame)."
  [props]
  (if-let [rf-id (:rf/id props)]
    [slider-reframe rf-id props]
    [slider-local props]))
