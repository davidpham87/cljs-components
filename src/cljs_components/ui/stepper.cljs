(ns cljs-components.ui.stepper
  "Thin Reagent accessible stepper adapter (linear or non-linear)."
  (:require [cljs-components.headless.stepper :as stp]
            [cljs-components.rf.stepper :as rf-stp]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- indicator-text
  [status idx]
  (case status
    :completed "✓"
    :error "!"
    (str (inc idx))))

(defn- render-step
  [slots st steps {:step/keys [id label description] :as step} idx on-go-to]
  (let [status (stp/step-status st step idx)
        ds {:data-state (name status)}
        last? (= idx (dec (count steps)))]
    ^{:key (str id)}
    [:li (style/slot-attrs slots :step nil (stp/build-step-attrs st step idx))
     [:button (merge (style/slot-attrs slots :trigger nil
                                       (stp/build-trigger-attrs
                                        st steps step idx))
                     {:on-click #(on-go-to idx)})
      [:span (style/slot-attrs slots :indicator ds)
       (indicator-text status idx)]
      [:span (style/slot-attrs slots :content)
       [:span (style/slot-attrs slots :title) label]
       (when description
         [:span (style/slot-attrs slots :description) description])]]
     (when-not last?
       [:span (style/slot-attrs slots :connector ds {:aria-hidden "true"})])]))

(defn- render-actions
  [slots st steps {:stepper/keys [show-actions? prev-label next-label]}
   {:keys [on-prev on-next]}]
  (when show-actions?
    [:div (style/slot-attrs slots :actions)
     [:button (style/slot-attrs slots :prev-btn nil
                                {:type "button"
                                 :disabled (not (stp/can-retreat? st steps))
                                 :on-click on-prev})
      (or prev-label "Back")]
     [:button (style/slot-attrs slots :next-btn nil
                                {:type "button"
                                 :disabled (not (stp/can-advance? st steps))
                                 :on-click on-next})
      (or next-label "Next")]]))

(defn- render-stepper
  [st steps props handlers]
  (let [slots (style/resolve-slots props :stepper st)]
    [:nav (style/slot-attrs slots :root nil (stp/build-root-attrs st props))
     [:ol (style/slot-attrs slots :list)
      (map-indexed #(render-step slots st steps %2 %1 (:on-go-to handlers))
                   steps)]
     (render-actions slots st steps props handlers)]))

(defn- rf-handlers
  [rf-id steps props]
  {:on-go-to #(do (rf/dispatch-sync [::rf-stp/go-to rf-id steps % props])
                  (when-let [f (:on-change props)] (f %)))
   :on-prev #(rf/dispatch-sync [::rf-stp/prev rf-id steps props])
   :on-next #(rf/dispatch-sync [::rf-stp/next rf-id steps props])})

(defn- local-handlers
  [st-atom steps props]
  {:on-go-to #(let [nxt (swap! st-atom stp/go-to steps %)]
                (when-let [f (:on-change props)]
                  (f (:stepper/current-idx nxt))))
   :on-prev #(let [nxt (swap! st-atom stp/go-prev steps)]
               (when-let [f (:on-change props)]
                 (f (:stepper/current-idx nxt))))
   :on-next #(let [nxt (swap! st-atom stp/go-next steps)]
               (when-let [f (:on-change props)]
                 (f (:stepper/current-idx nxt))))})

(defn- stepper-reframe
  [rf-id steps props]
  (r/with-let [_ (rf/dispatch-sync [::rf-stp/init rf-id props])]
    (when (contains? props :stepper/current-idx)
      (rf/dispatch-sync
       [::rf-stp/reconcile rf-id steps (:stepper/current-idx props) props]))
    (let [st (or @(rf/subscribe [::rf-stp/state rf-id])
                 (stp/init-state props))]
      (render-stepper st steps props (rf-handlers rf-id steps props)))
    (finally (rf/dispatch [::rf-stp/dispose rf-id]))))

(defn- stepper-local
  [steps props]
  (r/with-let [st-atom (r/atom (stp/init-state props))]
    (when (contains? props :stepper/current-idx)
      (let [cur @st-atom
            nxt (stp/reconcile-external cur steps
                                        (:stepper/current-idx props))]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (render-stepper @st-atom steps props (local-handlers st-atom steps props))))

(defn stepper
  "Renders an accessible linear or non-linear stepper."
  [{:stepper/keys [steps] rf-id :rf/id :as props}]
  (let [steps-vec (vec (or steps []))]
    (if rf-id
      [stepper-reframe rf-id steps-vec props]
      [stepper-local steps-vec props])))
