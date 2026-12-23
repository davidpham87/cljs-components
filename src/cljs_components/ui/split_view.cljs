(ns cljs-components.ui.split-view
  "Thin Reagent split-view with isolated controlled, local, or :rf/id state."
  (:require [cljs-components.headless.split-view :as sv]
            [cljs-components.rf.split-view :as rf-sv]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- handle-mobile-key!
  [state side set-tab! ^js e]
  (when-let [next-side (sv/mobile-tab-key-intent side (.-key e))]
    (.preventDefault e)
    (set-tab! next-side)
    (let [tid (sv/tab-id (:split/id state) next-side)]
      (when-let [el (.getElementById js/document tid)]
        (.focus el)))))

(defn- mobile-tab-bar
  [slots state left-label right-label set-tab!]
  [:div (style/slot-attrs slots :mobile-bar nil
                          {:role "tablist" :aria-label "Panel switcher"})
   (for [[side lbl] [[:left left-label] [:right right-label]]]
     ^{:key (name side)}
     [:button
      (merge (style/slot-attrs slots :mobile-tab nil
                               (sv/build-mobile-tab-attrs state side))
             {:on-click #(set-tab! side)
              :on-key-down #(handle-mobile-key! state side set-tab! %)})
      lbl])])

(defn- desktop-mode-bar
  [slots state left-label right-label set-mode!]
  [:div (style/slot-attrs slots :desktop-bar)
   [:div (style/slot-attrs slots :mode-group nil
                           {:role "group" :aria-label "Layout mode"})
    (for [[mode lbl] [[:split "Split"] [:left left-label] [:right right-label]]]
      ^{:key (name mode)}
      [:button
       (merge (style/slot-attrs slots :mode-btn nil
                                (sv/build-mode-btn-attrs state mode))
              {:on-click #(set-mode! mode)})
       lbl])]])

(defn- release-drag!
  [dragging? ^js e]
  (reset! dragging? false)
  (let [el (.-currentTarget e)]
    (when (and el (fn? (.-releasePointerCapture el)))
      (try (.releasePointerCapture el (.-pointerId e))
           (catch :default _ nil)))))

(defn- handle-pointer-down!
  [dragging? ^js e]
  (when (= 0 (.-button e))
    (.preventDefault e)
    (reset! dragging? true)
    (let [el (.-currentTarget e)]
      (when (fn? (.-setPointerCapture el))
        (.setPointerCapture el (.-pointerId e))))))

(defn- handle-pointer-move!
  [dragging? panes-el set-pct! ^js e]
  (when (and @dragging? @panes-el)
    (let [rect (.getBoundingClientRect @panes-el)
          w (.-width rect)]
      (when (pos? w)
        (set-pct! (* 100 (/ (- (.-clientX e) (.-left rect)) w)))))))

(defn- handle-events
  [state panes-el dragging? set-pct!]
  {:on-pointer-down #(handle-pointer-down! dragging? %)
   :on-pointer-move #(handle-pointer-move! dragging? panes-el set-pct! %)
   :on-pointer-up #(release-drag! dragging? %)
   :on-pointer-cancel #(reset! dragging? false)
   :on-double-click #(set-pct! (sv/ratio->pct (:split/ratio state)))
   :on-key-down (fn [^js e]
                  (when-let [nxt (sv/handle-key-intent
                                  state (.-key e) (boolean (.-shiftKey e)))]
                    (.preventDefault e)
                    (set-pct! (:split/pct nxt))))})

(defn- render-handle
  [slots state props panes-el dragging? set-pct!]
  [:div (merge (style/slot-attrs slots :handle nil
                                 (sv/build-handle-attrs state props))
               (handle-events state panes-el dragging? set-pct!))])

(defn- panes-attrs
  [slots state resizable? set-panes!]
  (let [pct (or (:split/pct state) (sv/ratio->pct (:split/ratio state)))
        inline-grid? (and resizable? (= :split (:split/desktop-mode state)))]
    (style/slot-attrs
     slots :panes nil
     (cond-> {:ref set-panes!}
       inline-grid? (assoc :style {"--cc-split-pct" (str pct "%")})))))

(defn- render-split
  [state set-tab! set-mode! set-pct! panes-el dragging? set-panes! props l r]
  (let [resizable? (boolean (:split/resizable? props))
        sk-state (assoc state :split/resizable? resizable?)
        slots (style/resolve-slots props :split-view sk-state)
        left-lbl (or (:split/left-label props) "Workspace")
        right-lbl (or (:split/right-label props) "Details")
        ratio-str (name (:split/ratio state))]
    [:div (style/slot-attrs slots :root nil {:data-ratio ratio-str})
     (mobile-tab-bar slots state left-lbl right-lbl set-tab!)
     (desktop-mode-bar slots state left-lbl right-lbl set-mode!)
     [:div (panes-attrs slots state resizable? set-panes!)
      [:div (style/slot-attrs slots :pane nil
                              (sv/build-pane-attrs state :left)) l]
      (when resizable?
        (render-handle slots state props panes-el dragging? set-pct!))
      [:div (style/slot-attrs slots :pane nil
                              (sv/build-pane-attrs state :right)) r]]]))

(defn- fire-cb
  [f v]
  (when (fn? f) (f v)))

(defn- clamp-for
  [st pct]
  (sv/clamp-pct pct (:split/min-pct st) (:split/max-pct st)))

(defn- split-reframe
  [rf-id props left right]
  (r/with-let [_ (rf/dispatch-sync [::rf-sv/init rf-id props])
               panes-el (atom nil)
               dragging? (atom false)
               set-panes! #(reset! panes-el %)]
    (let [raw (or @(rf/subscribe [::rf-sv/state rf-id]) (sv/init-state props))
          st (sv/reconcile-props raw props)
          set-tab! #(do (rf/dispatch-sync
                         [::rf-sv/set-mobile-tab rf-id % props])
                        (fire-cb (:on-tab-change props) %))
          set-mode! #(do (rf/dispatch-sync
                          [::rf-sv/set-desktop-mode rf-id % props])
                         (fire-cb (:on-mode-change props) %))
          set-pct! #(let [cl (clamp-for st %)]
                      (rf/dispatch-sync [::rf-sv/set-pct rf-id cl props])
                      (fire-cb (:on-pct-change props) cl))]
      (render-split st set-tab! set-mode! set-pct! panes-el dragging?
                    set-panes! props left right))
    (finally (rf/dispatch [::rf-sv/dispose rf-id]))))

(defn- split-local
  [props left right]
  (r/with-let [st-atom (r/atom (sv/init-state props))
               panes-el (atom nil)
               dragging? (atom false)
               set-panes! #(reset! panes-el %)]
    (let [st (sv/reconcile-props @st-atom props)
          set-tab! #(do (swap! st-atom sv/set-mobile-tab %)
                        (fire-cb (:on-tab-change props) %))
          set-mode! #(do (swap! st-atom sv/set-desktop-mode %)
                         (fire-cb (:on-mode-change props) %))
          set-pct! #(let [cl (sv/clamp-pct % (:split/min-pct st)
                                           (:split/max-pct st))]
                      (swap! st-atom sv/set-pct cl)
                      (fire-cb (:on-pct-change props) cl))]
      (render-split st set-tab! set-mode! set-pct! panes-el dragging?
                    set-panes! props left right))))

(defn split-view
  "Renders an isolated two-pane split view (controlled, local, or :rf/id)."
  [props left right]
  (if-let [rf-id (:rf/id props)]
    [split-reframe rf-id props left right]
    [split-local props left right]))
