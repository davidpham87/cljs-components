(ns cljs-components.ui.text-input
  "Thin Reagent adapters for text-input, text-field, and textarea."
  (:require [cljs-components.headless.text-input :as ti]
            [cljs-components.rf.text-input :as rf-in]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn dom-key-event
  "Normalizes a React/DOM KeyboardEvent into a pure map with IME flags."
  [^js e]
  (let [native (.-nativeEvent e)]
    {:key (.-key e)
     :key-code (or (.-keyCode e) (when native (.-keyCode native)))
     :is-composing? (boolean (or (.-isComposing e)
                                 (when native (.-isComposing native))))
     :shift? (boolean (.-shiftKey e))
     :ctrl? (boolean (.-ctrlKey e))
     :meta? (boolean (.-metaKey e))}))

(defn- cancel-local-timer!
  [timer-atom]
  (when-let [h @timer-atom]
    (js/clearTimeout h)
    (reset! timer-atom nil)))

(defn- schedule-local-debounce!
  [timer-atom state-atom props ms val]
  (cancel-local-timer! timer-atom)
  (reset! timer-atom
          (js/setTimeout
           (fn []
             (reset! timer-atom nil)
             (swap! state-atom assoc :input/committed-value val
                    :input/dirty? false :input/debounce-pending? false)
             (when-let [f (:on-commit props)] (f val)))
           ms)))

(defn- run-local-effect!
  [timer-atom state-atom props ^js dom-evt [kind a b]]
  (case kind
    :fx/prevent-default (when dom-evt (.preventDefault dom-evt))
    :fx/cancel-debounce (cancel-local-timer! timer-atom)
    :fx/emit-commit (when-let [f (:on-commit props)] (f a))
    :fx/schedule-debounce (schedule-local-debounce!
                           timer-atom state-atom props a b)
    :fx/focus-input (when-let [el (and a (.getElementById js/document a))]
                      (.focus el))
    nil))

(defn- apply-local!
  [state-atom timer-atom props dom-evt {:keys [state effects]}]
  (reset! state-atom state)
  (doseq [fx effects]
    (run-local-effect! timer-atom state-atom props dom-evt fx)))

(defn- rf-key-down!
  [rf-id props ^js e]
  (let [ke (dom-key-event e)]
    (when (or (= "Enter" (:key ke)) (= "Escape" (:key ke)))
      (let [st @(rf/subscribe [::rf-in/state rf-id])
            res (ti/on-key-down (or st (ti/init-state props)) ke props)]
        (when (some #(= :fx/prevent-default (first %)) (:effects res))
          (.preventDefault e))))
    (rf/dispatch-sync [::rf-in/key-down rf-id ke props])))

(defn- rf-handlers
  [rf-id props]
  {:on-change (fn [^js e]
                (let [v (.. e -target -value)]
                  (rf/dispatch-sync [::rf-in/change rf-id v props])
                  (when-let [f (:on-change props)] (f v))))
   :on-comp-start #(rf/dispatch-sync [::rf-in/composition-start rf-id props])
   :on-comp-end #(rf/dispatch-sync [::rf-in/composition-end rf-id
                                    (.. % -target -value) props])
   :on-focus #(rf/dispatch-sync [::rf-in/focus rf-id props])
   :on-blur #(rf/dispatch-sync [::rf-in/blur rf-id props])
   :on-key-down #(rf-key-down! rf-id props %)
   :on-clear #(rf/dispatch-sync [::rf-in/clear rf-id props])
   :on-toggle-pw #(rf/dispatch-sync [::rf-in/toggle-password rf-id props])})

(defn- local-handlers
  [st-atom timer-atom props]
  {:on-change (fn [^js e]
                (let [v (.. e -target -value)]
                  (apply-local! st-atom timer-atom props e
                                (ti/on-change @st-atom v props))
                  (when-let [f (:on-change props)] (f v))))
   :on-comp-start #(swap! st-atom ti/on-composition-start)
   :on-comp-end #(apply-local! st-atom timer-atom props %
                               (ti/on-composition-end
                                @st-atom (.. % -target -value) props))
   :on-focus #(swap! st-atom ti/on-focus)
   :on-blur #(apply-local! st-atom timer-atom props nil
                           (ti/on-blur @st-atom props))
   :on-key-down #(apply-local! st-atom timer-atom props %
                               (ti/on-key-down @st-atom (dom-key-event %)
                                               props))
   :on-clear #(apply-local! st-atom timer-atom props nil
                            (ti/clear @st-atom props))
   :on-toggle-pw #(swap! st-atom ti/toggle-password)})

(defn- sync-textarea-height!
  [^js el]
  (when el
    (set! (.-height (.-style el)) "auto")
    (set! (.-height (.-style el)) (str (.-scrollHeight el) "px"))))

(defn- compose-key-down
  [internal-fn props-fn extra-fn]
  (let [user-fns (vec (distinct (remove nil? [extra-fn props-fn])))]
    (if (seq user-fns)
      (fn [^js e]
        (doseq [f user-fns] (f e))
        (when (and internal-fn (not (.-defaultPrevented e)))
          (internal-fn e)))
      internal-fn)))

(defn make-ctrl-attrs
  "Builds merged input/textarea DOM attrs with IME/caret-safe handlers."
  [state props handlers slot-attrs extra]
  (let [base (ti/build-input-attrs state props)
        kd (compose-key-down (:on-key-down handlers)
                             (:on-key-down props)
                             (:on-key-down extra))]
    (merge base slot-attrs extra
           {:on-change (:on-change handlers)
            :on-composition-start (:on-comp-start handlers)
            :on-composition-end (:on-comp-end handlers)
            :on-focus (:on-focus handlers)
            :on-blur (:on-blur handlers)
            :on-key-down kd})))

(defn with-input-controller
  "Runs render-fn with [state handlers] in either Re-frame or Controlled mode."
  [props render-fn]
  (if-let [rf-id (:rf/id props)]
    (r/with-let [_ (rf/dispatch-sync [::rf-in/init rf-id props])]
      (when (contains? props :input/value)
        (let [ext (:input/value props)]
          (rf/dispatch-sync [::rf-in/reconcile rf-id ext props])))
      (let [st (or @(rf/subscribe [::rf-in/state rf-id])
                   (ti/init-state props))]
        (render-fn st (rf-handlers rf-id props)))
      (finally (rf/dispatch [::rf-in/dispose rf-id])))
    (r/with-let [st-atom (r/atom (ti/init-state props))
                 timer-atom (atom nil)]
      (when (contains? props :input/value)
        (let [cur @st-atom
              nxt (ti/reconcile-external cur (:input/value props) props)]
          (when-not (identical? cur nxt) (reset! st-atom nxt))))
      (render-fn @st-atom (local-handlers st-atom timer-atom props))
      (finally (cancel-local-timer! timer-atom)))))

(defn text-input
  "Renders a bare accessible <input> in Controlled or Re-frame mode."
  [props]
  (with-input-controller
   props
   (fn [st handlers]
     (let [slots (style/resolve-slots props :text-input st)
           s-attrs (style/slot-attrs slots :root (ti/build-slot-state st props))]
       [:input (make-ctrl-attrs st props handlers s-attrs nil)]))))

(defn- field-header
  [st props slots]
  [:<>
   (when-let [lbl (:input/label props)]
     [:label (style/slot-attrs slots :label nil {:for (:input/id st)})
      lbl
      (when (:input/required? props)
        [:span (style/slot-attrs slots :required {:aria-hidden "true"}) "*"])])
   (when-let [help (:input/helper props)]
     [:div (style/slot-attrs slots :helper nil
                             {:id (ti/helper-id (:input/id st))})
      help])])

(defn- field-actions
  [st props slots handlers]
  [:<>
   (when (and (:input/clearable? props) (not (empty? (:input/draft st)))
              (not (:input/disabled? props)))
     [:button (style/slot-attrs slots :clear-btn nil
                                {:type "button"
                                 :aria-label "Clear input"
                                 :on-click (:on-clear handlers)})
      "Clear"])
   (when (= :password (:input/type props))
     [:button (style/slot-attrs slots :toggle-btn nil
                                {:type "button"
                                 :aria-pressed (boolean
                                                (:input/password-shown? st))
                                 :aria-label (if (:input/password-shown? st)
                                               "Hide password"
                                               "Show password")
                                 :on-click (:on-toggle-pw handlers)})
      (if (:input/password-shown? st) "Hide" "Show")])])

(defn- field-footer
  [st props slots]
  (let [show-err? (and (not (:input/valid? st)) (seq (:input/errors st)))
        show-cnt? (:input/show-counter? props)
        max-len (:input/max-length props)]
    (when (or show-err? show-cnt?)
      [:div (style/slot-attrs slots :footer)
       (when show-err?
         [:div (style/slot-attrs slots :error nil
                                 {:id (ti/error-id (:input/id st))
                                  :role "alert"})
          (str (:error/message (first (:input/errors st))))])
       (when show-cnt?
         [:div (style/slot-attrs slots :counter nil
                                 {:id (ti/counter-id (:input/id st))})
          (str (count (:input/draft st))
               (when max-len (str "/" max-len)))])])))

(defn- render-field
  [st handlers props]
  (let [slots (style/resolve-slots props :text-field st)
        s-state (ti/build-slot-state st props)
        in-attrs (make-ctrl-attrs st props handlers
                                  (style/slot-attrs slots :input s-state) nil)]
    [:div (style/slot-attrs slots :root s-state)
     [field-header st props slots]
     [:div (style/slot-attrs slots :control s-state)
      (when-let [pre (:input/prefix props)]
        [:span (style/slot-attrs slots :prefix) pre])
      [:input in-attrs]
      [field-actions st props slots handlers]
      (when-let [suf (:input/suffix props)]
        [:span (style/slot-attrs slots :suffix) suf])]
     [field-footer st props slots]]))

(defn text-field
  "Renders a full accessible field: label, hint above control, actions, error."
  [props]
  (with-input-controller props #(render-field %1 %2 props)))

(defn textarea
  "Renders a multiline IME-safe <textarea> with optional auto-grow."
  [props]
  (let [ta-props (assoc props :input/type :textarea)]
    (with-input-controller
     ta-props
     (fn [st handlers]
       (let [slots (style/resolve-slots ta-props :textarea st)
             s-attrs (style/slot-attrs slots :root
                                       (ti/build-slot-state st ta-props))
             extra (cond-> {}
                     (:input/rows ta-props) (assoc :rows (:input/rows ta-props))
                     (:input/auto-grow? ta-props)
                     (assoc :ref sync-textarea-height!))]
         [:textarea (make-ctrl-attrs st ta-props handlers s-attrs extra)])))))
