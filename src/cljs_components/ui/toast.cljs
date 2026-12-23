(ns cljs-components.ui.toast
  "Thin Reagent toast-item and toast-viewport adapters."
  (:require [cljs-components.headless.toast :as toast]
            [cljs-components.rf.toast :as rf-toast]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- item-actions
  [slots item on-action on-dismiss]
  (let [tid (:toast/id item)
        act-lbl (:toast/action-label item)]
    [:div (style/slot-attrs slots :actions)
     (when act-lbl
       [:button (style/slot-attrs
                 slots :action-btn nil
                 {:type "button"
                  :on-click #(when on-action (on-action tid item))})
        act-lbl])
     [:button (style/slot-attrs
               slots :close-btn nil
               {:type "button"
                :aria-label "Dismiss notification"
                :on-click #(when on-dismiss (on-dismiss tid))})
      "×"]]))

(defn- item-content
  [slots item]
  [:div (style/slot-attrs slots :content)
   (when-let [title (:toast/title item)]
     [:div (style/slot-attrs slots :title) title])
   (when-let [desc (:toast/description item)]
     [:div (style/slot-attrs slots :description) desc])])

(defn toast-item
  "Renders a single accessible toast notification with optional undo action."
  [props item]
  (let [slots (style/resolve-slots props :toast-item item)
        tid (:toast/id item)
        on-action (or (:toast/on-action item) (:on-action props))
        pause! #(when-let [f (:on-pause props)] (f tid))
        resume! #(when-let [f (:on-resume props)] (f tid))
        attrs (merge (style/slot-attrs slots :root nil
                                       (toast/build-item-attrs item))
                     {:on-mouse-enter pause! :on-mouse-leave resume!
                      :on-focus pause! :on-blur resume!})]
    [:div attrs
     (item-content slots item)
     (item-actions slots item on-action (:on-dismiss props))]))

(defn- render-viewport
  [st props handlers]
  (let [slots (style/resolve-slots props :toast-viewport st)
        item-props (cond-> (merge (select-keys props [:skin :on-action])
                                  handlers)
                     (:toast/item-slots props)
                     (assoc :slots (:toast/item-slots props))
                     (:toast/item-slot-mode props)
                     (assoc :slot-mode (:toast/item-slot-mode props)))]
    [:div (style/slot-attrs slots :root nil
                            (toast/build-viewport-attrs st props))
     (for [item (:toast/items st)]
       ^{:key (str (:toast/id item))}
       [toast-item item-props item])]))

(defn- viewport-reframe
  [rf-id props]
  (r/with-let [_ (rf/dispatch-sync [::rf-toast/init rf-id props])]
    (let [st (or @(rf/subscribe [::rf-toast/state rf-id])
                 (toast/init-state props))
          handlers {:on-dismiss #(rf/dispatch [::rf-toast/dismiss rf-id %])
                    :on-pause #(rf/dispatch [::rf-toast/pause rf-id %])
                    :on-resume #(rf/dispatch [::rf-toast/resume rf-id %])}]
      (render-viewport st props handlers))
    (finally (rf/dispatch [::rf-toast/dispose rf-id]))))

(defn toast-viewport
  "Renders a bounded FIFO toast viewport in Controlled or Re-frame mode."
  [props]
  (if-let [rf-id (:rf/id props)]
    [viewport-reframe rf-id props]
    (let [st (toast/init-state props)
          handlers {:on-dismiss (:on-dismiss props)
                    :on-pause (:on-pause props)
                    :on-resume (:on-resume props)}]
      (render-viewport st props handlers))))
