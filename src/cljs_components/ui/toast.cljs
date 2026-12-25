(ns cljs-components.ui.toast
  "Thin Reagent toast-item and toast-viewport adapters."
  (:require [cljs-components.headless.toast :as toast]
            [cljs-components.rf.toast :as rf-toast]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- item-actions
  [slots {:toast/keys [id action-label] :as item} on-action on-dismiss]
  [:div (style/slot-attrs slots :actions)
   (when action-label
     [:button (style/slot-attrs
               slots :action-btn nil
               {:type "button"
                :on-click #(when on-action (on-action id item))})
      action-label])
   [:button (style/slot-attrs
             slots :close-btn nil
             {:type "button"
              :aria-label "Dismiss notification"
              :on-click #(when on-dismiss (on-dismiss id))})
    "×"]])

(defn- item-content
  [slots {:toast/keys [title description]}]
  [:div (style/slot-attrs slots :content)
   (when title [:div (style/slot-attrs slots :title) title])
   (when description [:div (style/slot-attrs slots :description) description])])

(defn- set-flag!
  [flags-atom flag value tid {:keys [on-pause on-resume]}]
  (let [prev @flags-atom
        was-paused? (or (:hovered? prev) (:focused? prev))
        nxt (swap! flags-atom assoc flag value)
        now-paused? (or (:hovered? nxt) (:focused? nxt))]
    (cond
      (and now-paused? (not was-paused?))
      (when on-pause (on-pause tid))
      (and (not now-paused?) was-paused?)
      (when on-resume (on-resume tid)))))

(defn- handle-toast-blur!
  [flags-atom tid props ^js e]
  (let [cur (.-currentTarget e)
        rel (.-relatedTarget e)
        inside? (and cur rel (fn? (.-contains cur)) (.contains cur rel))]
    (when-not inside?
      (set-flag! flags-atom :focused? false tid props))))

(defn- handle-toast-key!
  [tid {:keys [on-dismiss] :as props} ^js e]
  (let [ke {:key (.-key e)
            :ctrl? (boolean (.-ctrlKey e))
            :meta? (boolean (.-metaKey e))
            :alt? (boolean (.-altKey e))
            :shift? (boolean (.-shiftKey e))}
        {:keys [prevent-default? dismiss?]} (toast/on-item-key-down tid ke)]
    (when prevent-default? (.preventDefault e))
    (when (and dismiss? on-dismiss)
      (on-dismiss tid))))

(defn toast-item
  "Renders a single accessible toast notification with optional undo action."
  [{:keys [on-action on-dismiss] :as props}
   {:toast/keys [id] item-action :toast/on-action :as item}]
  (r/with-let [flags (atom {:hovered? false :focused? false})]
    (let [slots (style/resolve-slots props :toast-item item)
          action-fn (or item-action on-action)
          attrs (merge (style/slot-attrs slots :root nil
                                         (toast/build-item-attrs item))
                       {:tab-index -1
                        :on-mouse-enter #(set-flag! flags :hovered? true
                                                    id props)
                        :on-mouse-leave #(set-flag! flags :hovered? false
                                                    id props)
                        :on-focus #(set-flag! flags :focused? true id props)
                        :on-blur #(handle-toast-blur! flags id props %)
                        :on-key-down #(handle-toast-key! id props %)})]
      [:div attrs
       (item-content slots item)
       (item-actions slots item action-fn on-dismiss)])))

(defn- render-viewport
  [{:toast/keys [items] :as st}
   {:toast/keys [item-slots item-slot-mode] :as props}
   handlers]
  (let [slots (style/resolve-slots props :toast-viewport st)
        item-props (cond-> (merge (select-keys props [:skin :on-action])
                                  handlers)
                     item-slots (assoc :slots item-slots)
                     item-slot-mode (assoc :slot-mode item-slot-mode))]
    [:div (style/slot-attrs slots :root nil
                            (toast/build-viewport-attrs st props))
     (for [{:toast/keys [id] :as item} items]
       ^{:key (str id)}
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
  [{rf-id :rf/id :keys [on-dismiss on-pause on-resume] :as props}]
  (if rf-id
    [viewport-reframe rf-id props]
    (let [st (toast/init-state props)
          handlers {:on-dismiss on-dismiss
                    :on-pause on-pause
                    :on-resume on-resume}]
      (render-viewport st props handlers))))
