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

(defn- render-split
  [state set-tab! set-mode! props left right]
  (let [slots (style/resolve-slots props :split-view state)
        left-lbl (or (:split/left-label props) "Workspace")
        right-lbl (or (:split/right-label props) "Details")
        ratio-str (name (:split/ratio state))]
    [:div (style/slot-attrs slots :root nil {:data-ratio ratio-str})
     (mobile-tab-bar slots state left-lbl right-lbl set-tab!)
     (desktop-mode-bar slots state left-lbl right-lbl set-mode!)
     [:div (style/slot-attrs slots :panes)
      [:div (style/slot-attrs slots :pane nil
                              (sv/build-pane-attrs state :left)) left]
      [:div (style/slot-attrs slots :pane nil
                              (sv/build-pane-attrs state :right)) right]]]))

(defn- fire-cb
  [f v]
  (when (fn? f) (f v)))

(defn- split-reframe
  [rf-id props left right]
  (r/with-let [_ (rf/dispatch-sync [::rf-sv/init rf-id props])]
    (let [raw (or @(rf/subscribe [::rf-sv/state rf-id]) (sv/init-state props))
          st (sv/reconcile-props raw props)
          set-tab! #(do (rf/dispatch-sync
                         [::rf-sv/set-mobile-tab rf-id % props])
                        (fire-cb (:on-tab-change props) %))
          set-mode! #(do (rf/dispatch-sync
                          [::rf-sv/set-desktop-mode rf-id % props])
                         (fire-cb (:on-mode-change props) %))]
      (render-split st set-tab! set-mode! props left right))
    (finally (rf/dispatch [::rf-sv/dispose rf-id]))))

(defn- split-local
  [props left right]
  (r/with-let [st-atom (r/atom (sv/init-state props))]
    (let [st (sv/reconcile-props @st-atom props)
          set-tab! #(do (swap! st-atom sv/set-mobile-tab %)
                        (fire-cb (:on-tab-change props) %))
          set-mode! #(do (swap! st-atom sv/set-desktop-mode %)
                         (fire-cb (:on-mode-change props) %))]
      (render-split st set-tab! set-mode! props left right))))

(defn split-view
  "Renders an isolated two-pane split view (controlled, local, or :rf/id)."
  [props left right]
  (if-let [rf-id (:rf/id props)]
    [split-reframe rf-id props left right]
    [split-local props left right]))
