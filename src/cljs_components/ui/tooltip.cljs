(ns cljs-components.ui.tooltip
  "Thin Reagent hoverable/dismissible tooltip adapter (WCAG 1.4.13)."
  (:require [cljs-components.headless.tooltip :as tip]
            [cljs-components.style.core :as style]
            [reagent.core :as r]))

(defn- clear-timer!
  [t-atom]
  (when-let [h @t-atom]
    (js/clearTimeout h)
    (reset! t-atom nil)))

(defn- run-effect!
  [st-atom open-t close-t [kind ms]]
  (case kind
    :fx/cancel-open (clear-timer! open-t)
    :fx/cancel-close (clear-timer! close-t)
    :fx/schedule-open
    (do (clear-timer! open-t)
        (reset! open-t
                (js/setTimeout
                 #(do (reset! open-t nil)
                      (reset! st-atom (:state (tip/on-open-timer @st-atom))))
                 ms)))
    :fx/schedule-close
    (do (clear-timer! close-t)
        (reset! close-t
                (js/setTimeout
                 #(do (reset! close-t nil)
                      (reset! st-atom (:state (tip/on-close-timer @st-atom))))
                 ms)))
    nil))

(defn- apply-step!
  [st-atom open-t close-t {:keys [state effects]}]
  (reset! st-atom state)
  (doseq [fx effects]
    (run-effect! st-atom open-t close-t fx)))

(defn- detach-esc!
  [esc-atom]
  (when-let [h @esc-atom]
    (when (exists? js/document)
      (.removeEventListener js/document "keydown" h))
    (reset! esc-atom nil)))

(defn- sync-esc!
  [esc-atom st-atom open-t close-t open?]
  (detach-esc! esc-atom)
  (when (and open? (exists? js/document))
    (let [h (fn [^js e]
              (when (= "Escape" (.-key e))
                (apply-step! st-atom open-t close-t
                             (tip/on-escape @st-atom))))]
      (.addEventListener js/document "keydown" h)
      (reset! esc-atom h))))

(defn- cleanup-tooltip!
  [open-t close-t esc-atom]
  (clear-timer! open-t)
  (clear-timer! close-t)
  (detach-esc! esc-atom))

(defn- root-attrs
  [slots st props st-atom open-t close-t]
  (let [open? (boolean (:tooltip/open? st))
        ds {:data-state (if open? "open" "closed")
            :data-placement (name (:tooltip/placement st))}]
    (merge (style/slot-attrs slots :root ds)
           {:on-key-down (fn [^js e]
                           (when (= "Escape" (.-key e))
                             (apply-step! st-atom open-t close-t
                                          (tip/on-escape @st-atom))))}
           (when (:tooltip/aria-label props)
             {:aria-label (:tooltip/aria-label props)}))))

(defn- render-tooltip
  [st props st-atom open-t close-t children]
  (let [slots (style/resolve-slots props :tooltip st)
        step! #(apply-step! st-atom open-t close-t (% @st-atom))]
    [:span (root-attrs slots st props st-atom open-t close-t)
     (into [:span (merge (style/slot-attrs
                          slots :trigger nil
                          (tip/build-trigger-attrs st props))
                         {:on-mouse-enter #(step! tip/on-trigger-enter)
                          :on-mouse-leave #(step! tip/on-trigger-leave)
                          :on-focus #(step! tip/on-focus)
                          :on-blur #(step! tip/on-blur)})]
           children)
     [:span (merge (style/slot-attrs
                    slots :content nil
                    (tip/build-content-attrs st props))
                   {:on-mouse-enter #(step! tip/on-content-enter)
                    :on-mouse-leave #(step! tip/on-content-leave)})
      (:tooltip/content props)]]))

(defn tooltip
  "Renders a hover/focus tooltip with delays, Escape dismiss, hover content."
  [props & children]
  (r/with-let [st-atom (r/atom (tip/init-state props))
               open-t (atom nil)
               close-t (atom nil)
               esc-atom (atom nil)]
    (let [st @st-atom]
      (sync-esc! esc-atom st-atom open-t close-t (boolean (:tooltip/open? st)))
      (render-tooltip st props st-atom open-t close-t children))
    (finally (cleanup-tooltip! open-t close-t esc-atom))))
