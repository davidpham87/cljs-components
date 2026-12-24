(ns cljs-components.ui.slider
  "Thin Reagent adapter for single and dual-thumb range WAI-ARIA slider."
  (:require [cljs-components.headless.slider :as sl]
            [cljs-components.rf.slider :as rf-sl]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- event->value
  [{s-min :slider/min s-max :slider/max :slider/keys [step]} track-el ^js e]
  (when track-el
    (let [^js rect (.getBoundingClientRect track-el)
          w (.-width rect)
          ratio (if (pos? w) (/ (- (.-clientX e) (.-left rect)) w) 0.0)]
      (sl/ratio->value ratio s-min s-max step))))

(defn- format-display
  [{:slider/keys [value mode]} {:slider/keys [format-value]}]
  (let [fmt (or format-value str)]
    (if (= :range mode)
      (str (fmt (first value)) " – " (fmt (second value)))
      (fmt value))))

(defn- render-marks
  [slots {s-min :slider/min s-max :slider/max} {:slider/keys [marks]}]
  (when-let [ms (seq marks)]
    [:div (style/slot-attrs slots :marks)
     (for [{mv :mark/value ml :mark/label} ms]
       (let [pct (sl/percent mv s-min s-max)]
         ^{:key (str mv)}
         [:span (style/slot-attrs slots :mark nil
                                  {:style {:left (str pct "%")}})
          (or ml (str mv))]))]))

(defn- render-thumb
  [slots {:slider/keys [mode value] s-min :slider/min s-max :slider/max :as st}
   idx on-key on-drag-start {:slider/keys [disabled?] :as props}]
  (let [cur (if (= :range mode) (nth value idx) value)
        pct (sl/percent cur s-min s-max)
        s-attr {:data-state (if disabled? "disabled" "idle")}
        attrs (merge (style/slot-attrs slots :thumb s-attr)
                     (sl/build-thumb-attrs st idx props)
                     {:style {:left (str pct "%")}
                      :on-key-down #(on-key idx %)
                      :on-pointer-down #(on-drag-start idx %)})]
    ^{:key (str "t-" idx)}
    [:span attrs]))

(defn- pointer-handlers
  [st drag-atom track-ref on-set {:slider/keys [disabled?]}]
  {:on-pointer-down (fn [^js e]
                      (when-not disabled?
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
  [{:slider/keys [mode] :as st} drag-atom track-ref on-set on-key
   {:slider/keys [disabled? label] :as props}]
  (let [slots (style/resolve-slots props :slider st)
        [start-p width-p] (sl/range-pcts st)
        thumbs (if (= :range mode) [0 1] [0])
        s-attr {:data-state (if disabled? "disabled" "idle")}
        on-ds (make-thumb-drag-fn drag-atom (boolean disabled?))]
    [:div (style/slot-attrs slots :root s-attr)
     (when label
       [:div (style/slot-attrs slots :label) label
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
  [rf-id {:slider/keys [value large-step] :as props}]
  (r/with-let [drag-atom (atom nil)
               track-ref (atom nil)
               _ (rf/dispatch-sync [::rf-sl/init rf-id props])]
    (when (contains? props :slider/value)
      (rf/dispatch-sync [::rf-sl/reconcile rf-id value props]))
    (let [st (or @(rf/subscribe [::rf-sl/state rf-id]) (sl/init-state props))
          on-set #(rf/dispatch-sync [::rf-sl/set-thumb rf-id %1 %2 props])
          on-key (fn [idx ^js e]
                   (let [res (sl/on-key-down st idx (.-key e) large-step)]
                     (when (:prevent-default? res)
                       (.preventDefault e)
                       (rf/dispatch-sync [::rf-sl/key-down rf-id idx
                                          (.-key e) props]))))]
      (render-body st drag-atom track-ref on-set on-key props))
    (finally (rf/dispatch [::rf-sl/dispose rf-id]))))

(defn- local-slider-key!
  [st-atom {:slider/keys [large-step] :keys [on-change]} idx ^js e]
  (let [res (sl/on-key-down @st-atom idx (.-key e) large-step)]
    (when (:prevent-default? res)
      (.preventDefault e)
      (reset! st-atom (:state res))
      (when on-change
        (on-change (:slider/value (:state res)))))))

(defn- slider-local
  [{:slider/keys [value] :keys [on-change] :as props}]
  (r/with-let [st-atom (r/atom (sl/init-state props))
               drag-atom (atom nil)
               track-ref (atom nil)]
    (when (contains? props :slider/value)
      (let [cur @st-atom
            nxt (sl/reconcile-external cur value)]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (let [on-set (fn [idx v]
                   (let [nxt (swap! st-atom sl/set-thumb idx v)]
                     (when on-change
                       (on-change (:slider/value nxt)))))
          on-key #(local-slider-key! st-atom props %1 %2)]
      (render-body @st-atom drag-atom track-ref on-set on-key props))))

(defn slider
  "Renders an accessible single or range slider (Controlled or Re-frame)."
  [props]
  (if-let [rf-id (:rf/id props)]
    [slider-reframe rf-id props]
    [slider-local props]))
