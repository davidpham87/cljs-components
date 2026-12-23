(ns cljs-components.ui.date-picker
  "Thin Reagent date picker adapter (single or range, inline or popover)."
  (:require [cljs-components.headless.date-picker :as dp]
            [cljs-components.rf.date-picker :as rf-dp]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- today-iso
  []
  (let [d (js/Date.)]
    (dp/format-iso {:year (.getFullYear d)
                    :month (inc (.getMonth d))
                    :day (.getDate d)})))

(defn- format-display
  [state props]
  (let [v (:date-picker/value state)
        ph (or (:date-picker/placeholder props) "Select date")]
    (cond
      (string? v) v
      (and (map? v) (:start v) (:end v)) (str (:start v) " – " (:end v))
      (and (map? v) (:start v)) (str (:start v) " – …")
      :else ph)))

(defn- render-header
  [slots st handlers]
  [:div (style/slot-attrs slots :header)
   [:button (style/slot-attrs slots :nav-btn nil
                              {:type "button" :aria-label "Previous month"
                               :on-click (:on-prev handlers)}) "‹"]
   [:span (style/slot-attrs slots :month-label)
    (dp/month-label (:date-picker/view-year st) (:date-picker/view-month st))]
   [:button (style/slot-attrs slots :nav-btn nil
                              {:type "button" :aria-label "Next month"
                               :on-click (:on-next handlers)}) "›"]])

(defn- render-week
  [slots st props wi wk on-select]
  ^{:key wi}
  [:div (style/slot-attrs slots :week nil {:role "row"})
   (for [cell wk]
     ^{:key (:iso cell)}
     [:button (merge (style/slot-attrs slots :day nil
                                       (dp/build-day-attrs st cell props))
                     {:on-click #(on-select (:iso cell))})
      (:day (:date cell))])])

(defn- render-grid
  [slots st props handlers]
  (let [ws (:date-picker/week-start st)
        cells (dp/calendar-grid (:date-picker/view-year st)
                                (:date-picker/view-month st) ws)]
    [:div (merge (style/slot-attrs slots :grid nil
                                   {:id (dp/grid-id (:date-picker/id st))
                                    :role "grid"})
                 {:on-key-down (:on-key-down handlers)})
     [:div {:role "row"}
      (for [h (dp/weekday-headers ws)]
        ^{:key h}
        [:span (style/slot-attrs slots :weekday nil {:role "columnheader"}) h])]
     (map-indexed #(render-week slots st props %1 %2 (:on-select handlers))
                  (partition 7 cells))]))

(defn- render-footer
  [slots handlers]
  [:div (style/slot-attrs slots :footer)
   [:button (style/slot-attrs slots :today-btn nil
                              {:type "button"
                               :on-click #((:on-select handlers) (today-iso))})
    "Today"]
   [:button (style/slot-attrs slots :clear-btn nil
                              {:type "button"
                               :on-click (:on-clear handlers)})
    "Clear"]])

(defn- render-trigger
  [slots st props open? trig-ref on-toggle]
  [:button (merge (style/slot-attrs
                   slots :trigger nil
                   {:id (dp/trigger-id (:date-picker/id st))
                    :type "button"
                    :aria-expanded open?
                    :aria-haspopup "dialog"
                    :aria-controls (dp/grid-id (:date-picker/id st))})
                  {:ref #(reset! trig-ref %)
                   :on-click on-toggle})
   (format-display st props)])

(defn- render-view
  [st props handlers]
  (r/with-let [trig-ref (atom nil)]
    (let [inline? (boolean (:date-picker/inline? props))
          open? (or inline? (boolean (:date-picker/open? st)))
          slots (style/resolve-slots props :date-picker st)
          ds {:data-state (if open? "open" "closed")}
          h (assoc handlers :on-key-down #((:on-key-down handlers) % trig-ref))]
      [:div (style/slot-attrs slots :root ds)
       (when-not inline?
         (render-trigger slots st props open? trig-ref (:on-toggle handlers)))
       (when open?
         [:div (style/slot-attrs slots :popover ds)
          (render-header slots st h)
          (render-grid slots st props h)
          (render-footer slots h)])])))

(defn- rf-handlers
  [rf-id props]
  {:on-toggle #(rf/dispatch-sync [::rf-dp/toggle rf-id props])
   :on-prev #(rf/dispatch-sync [::rf-dp/prev-month rf-id props])
   :on-next #(rf/dispatch-sync [::rf-dp/next-month rf-id props])
   :on-select #(rf/dispatch-sync [::rf-dp/select rf-id % props])
   :on-clear #(rf/dispatch-sync [::rf-dp/clear rf-id props])
   :on-key-down (fn [^js e trig-ref]
                  (let [ke {:key (.-key e) :shift? (boolean (.-shiftKey e))}]
                    (when (#{"ArrowLeft" "ArrowRight" "ArrowUp" "ArrowDown"
                             "Home" "End" "PageUp" "PageDown"
                             "Enter" " " "Escape"} (:key ke))
                      (.preventDefault e)
                      (rf/dispatch-sync [::rf-dp/key-down rf-id ke props])
                      (when (and (= "Escape" (:key ke)) @trig-ref)
                        (.focus @trig-ref)))))})

(defn- local-handlers
  [st-atom props]
  {:on-toggle #(swap! st-atom update :date-picker/open? not)
   :on-prev #(swap! st-atom dp/shift-month -1)
   :on-next #(swap! st-atom dp/shift-month 1)
   :on-select #(let [nxt (swap! st-atom dp/select-date % props)]
                 (when-let [f (:on-change props)]
                   (f (:date-picker/value nxt))))
   :on-clear #(do (swap! st-atom assoc :date-picker/value nil)
                  (when-let [f (:on-change props)] (f nil)))
   :on-key-down (fn [^js e trig-ref]
                  (let [ke {:key (.-key e) :shift? (boolean (.-shiftKey e))}
                        res (dp/on-grid-key-down @st-atom ke props)]
                    (when (:prevent-default? res) (.preventDefault e))
                    (reset! st-atom (:state res))
                    (when (and (:selected? res) (fn? (:on-change props)))
                      ((:on-change props) (:date-picker/value (:state res))))
                    (when (and (:restore-focus? res) @trig-ref)
                      (.focus @trig-ref))))})

(defn- date-picker-reframe
  [rf-id props]
  (r/with-let [_ (rf/dispatch-sync [::rf-dp/init rf-id props])]
    (when (contains? props :date-picker/value)
      (rf/dispatch-sync
       [::rf-dp/reconcile rf-id (:date-picker/value props) props]))
    (let [st (or @(rf/subscribe [::rf-dp/state rf-id])
                 (dp/init-state props))]
      (render-view st props (rf-handlers rf-id props)))
    (finally (rf/dispatch [::rf-dp/dispose rf-id]))))

(defn- date-picker-local
  [props]
  (r/with-let [st-atom (r/atom (dp/init-state props))]
    (when (contains? props :date-picker/value)
      (let [cur @st-atom
            nxt (dp/reconcile-external cur (:date-picker/value props))]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (render-view @st-atom props (local-handlers st-atom props))))

(defn date-picker
  "Renders an accessible Gregorian date picker (single or range)."
  [props]
  (if-let [rf-id (:rf/id props)]
    [date-picker-reframe rf-id props]
    [date-picker-local props]))
