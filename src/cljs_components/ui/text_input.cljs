(ns cljs-components.ui.text-input
  "Thin Reagent adapters for text-input, text-field, and textarea."
  (:require [cljs-components.headless.text-input :as ti]
            [cljs-components.rf.text-input :as rf-in]
            [cljs-components.style.core :as style]
            [cljs-components.util.dom :as dom]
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
             (let [{:keys [state effects]}
                   (ti/commit-debounced @state-atom val)]
               (reset! state-atom state)
               (doseq [fx effects]
                 (run-local-effect! timer-atom state-atom props nil fx))))
           ms)))

(defn- run-local-effect!
  [timer-atom state-atom props ^js dom-evt [kind a b]]
  (case kind
    :fx/prevent-default (when dom-evt (.preventDefault dom-evt))
    :fx/cancel-debounce (cancel-local-timer! timer-atom)
    :fx/emit-commit (when-let [f (:on-commit props)] (f a))
    :fx/schedule-debounce (schedule-local-debounce!
                           timer-atom state-atom props a b)
    :fx/focus-input (dom/focus-by-id! a)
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

(defn- sync-textarea-height!
  [^js el]
  (when el
    (set! (.-height (.-style el)) "auto")
    (set! (.-height (.-style el)) (str (.-scrollHeight el) "px"))))

(defn- maybe-grow!
  [props ^js e]
  (when (and (:input/auto-grow? props) (.-target e))
    (sync-textarea-height! (.-target e))))

(defn- rf-handlers
  [rf-id props]
  {:on-change (fn [^js e]
                (let [v (.. e -target -value)]
                  (rf/dispatch-sync [::rf-in/change rf-id v props])
                  (maybe-grow! props e)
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
                  (maybe-grow! props e)
                  (when-let [f (:on-change props)] (f v))))
   :on-comp-start #(swap! st-atom ti/on-composition-start)
   :on-comp-end #(apply-local! st-atom timer-atom props %
                               (ti/on-composition-end
                                @st-atom (.. % -target -value) props))
   :on-focus #(swap! st-atom ti/on-focus)
   :on-blur #(apply-local! st-atom timer-atom props nil
                           (ti/on-blur @st-atom props))
   :on-key-down #(apply-local! st-atom timer-atom props %
                   (ti/on-key-down @st-atom (dom-key-event %) props))
   :on-clear #(apply-local! st-atom timer-atom props nil
                            (ti/clear @st-atom props))
   :on-toggle-pw #(swap! st-atom ti/toggle-password)})

(def ^:private passthrough-keys
  {:style :style :id :id :tab-index :tabIndex :tabIndex :tabIndex
   :auto-complete :autoComplete :autoComplete :autoComplete
   :input-mode :inputMode :inputMode :inputMode})

(defn- passthrough-attrs
  [props]
  (reduce-kv
   (fn [acc k v]
     (cond
       (nil? v) acc
       (contains? passthrough-keys k) (assoc acc (get passthrough-keys k) v)
       (and (keyword? k) (nil? (namespace k))
            (or (.startsWith (name k) "data-")
                (.startsWith (name k) "aria-")))
       (assoc acc k v)
       :else acc))
   {}
   props))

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
        pass (passthrough-attrs props)
        kd (compose-key-down (:on-key-down handlers)
                             (:on-key-down props)
                             (:on-key-down extra))]
    (merge base pass slot-attrs extra
           {:on-change (:on-change handlers)
            :on-composition-start (:on-comp-start handlers)
            :on-composition-end (:on-comp-end handlers)
            :on-focus (:on-focus handlers)
            :on-blur (:on-blur handlers)
            :on-key-down kd})))

(defn- rf-sub-ext-val
  [rf-sub]
  (when rf-sub
    (let [res @(rf/subscribe rf-sub)]
      (if (and (map? res) (contains? res :input/draft))
        res
        {:raw-val res}))))

(defn- resolve-local-ext
  [props sub-res]
  (let [raw-sub? (and sub-res (contains? sub-res :raw-val))]
    {:has-ext? (or (contains? props :input/value) raw-sub?)
     :ext (if raw-sub? (:raw-val sub-res) (:input/value props))
     :state-override (when (and sub-res (not raw-sub?)) sub-res)}))

(defn- local-controller
  [{rf-ev :rf/event :rf/keys [sub] :as props} render-fn]
  (r/with-let [st-atom (r/atom (ti/init-state props))
               timer-atom (atom nil)]
    (let [sub-res (rf-sub-ext-val sub)
          p (cond-> props
              (and rf-ev (not (:on-commit props)))
              (assoc :on-commit #(rf/dispatch (conj rf-ev %))))
          {:keys [has-ext? ext state-override]} (resolve-local-ext p sub-res)]
      (when has-ext?
        (let [cur @st-atom
              nxt (ti/reconcile-external cur ext p)]
          (when-not (identical? cur nxt) (reset! st-atom nxt))))
      (render-fn (or state-override @st-atom)
                 (local-handlers st-atom timer-atom p)))
    (finally (cancel-local-timer! timer-atom))))

(defn with-input-controller
  "Runs render-fn with [state handlers] in Re-frame, :rf/sub, or Controlled."
  [{rf-id :rf/id :rf/keys [sub] :as props} render-fn]
  (if rf-id
    (r/with-let [_ (rf/dispatch-sync [::rf-in/init rf-id props])]
      (when (contains? props :input/value)
        (let [ext (:input/value props)]
          (rf/dispatch-sync [::rf-in/reconcile rf-id ext props])))
      (let [st (or (when sub @(rf/subscribe sub))
                   @(rf/subscribe [::rf-in/state rf-id])
                   (ti/init-state props))]
        (render-fn st (rf-handlers rf-id props)))
      (finally (rf/dispatch [::rf-in/dispose rf-id])))
    (local-controller props render-fn)))

(defn text-input
  "Renders a bare accessible <input> in Controlled or Re-frame mode."
  [props]
  (with-input-controller
   props
   (fn [st handlers]
     (let [slots (style/resolve-slots props :text-input st)
           s-attrs (style/slot-attrs slots :root
                                     (ti/build-slot-state st props))]
       [:input (make-ctrl-attrs st props handlers s-attrs nil)]))))

(defn- field-header
  [{:input/keys [id]} {:input/keys [label required? helper]} slots]
  [:<>
   (when label
     [:label (style/slot-attrs slots :label nil {:for id})
      label
      (when required?
        [:span (style/slot-attrs slots :required {:aria-hidden "true"}) "*"])])
   (when helper
     [:div (style/slot-attrs slots :helper nil {:id (ti/helper-id id)})
      helper])])

(defn- field-actions
  [{:input/keys [draft password-shown?]}
   {:input/keys [clearable? disabled? read-only?] input-type :input/type}
   slots {:keys [on-clear on-toggle-pw]}]
  [:<>
   (when (and clearable? (not (empty? draft)) (not disabled?) (not read-only?))
     [:button (style/slot-attrs slots :clear-btn nil
                                {:type "button" :aria-label "Clear input"
                                 :on-click on-clear})
      "Clear"])
   (when (= :password input-type)
     [:button (style/slot-attrs slots :toggle-btn nil
                                {:type "button"
                                 :aria-pressed (boolean password-shown?)
                                 :aria-label (if password-shown?
                                               "Hide password" "Show password")
                                 :on-click on-toggle-pw})
      (if password-shown? "Hide" "Show")])])

(defn- field-footer
  [{:input/keys [id draft valid? errors]}
   {:input/keys [show-counter? max-length]} slots]
  (let [show-err? (and (not valid?) (seq errors))]
    (when (or show-err? show-counter?)
      [:div (style/slot-attrs slots :footer)
       (when show-err?
         [:div (style/slot-attrs slots :error nil
                                 {:id (ti/error-id id) :role "alert"})
          (str (:error/message (first errors)))])
       (when show-counter?
         [:div (style/slot-attrs slots :counter nil
                                 {:id (ti/counter-id id)})
          (str (count draft) (when max-length (str "/" max-length)))])])))

(defn- render-field
  [st handlers {:input/keys [prefix suffix] :as props}]
  (let [slots (style/resolve-slots props :text-field st)
        s-state (ti/build-slot-state st props)
        in-attrs (make-ctrl-attrs st props handlers
                                  (style/slot-attrs slots :input s-state) nil)]
    [:div (style/slot-attrs slots :root s-state)
     [field-header st props slots]
     [:div (style/slot-attrs slots :control s-state)
      (when prefix [:span (style/slot-attrs slots :prefix) prefix])
      [:input in-attrs]
      [field-actions st props slots handlers]
      (when suffix [:span (style/slot-attrs slots :suffix) suffix])]
     [field-footer st props slots]]))

(defn text-field
  "Renders a full accessible field: label, hint above control, actions, error."
  [props]
  (with-input-controller props #(render-field %1 %2 props)))

(defn textarea
  "Renders a multiline IME-safe <textarea> with auto-grow and :input/resize."
  [{:input/keys [resize rows auto-grow?] :as props}]
  (let [ta-props (assoc props :input/type :textarea)]
    (with-input-controller
     ta-props
     (fn [st handlers]
       (let [slots (style/resolve-slots ta-props :textarea st)
             s-attrs (style/slot-attrs slots :root
                                       (ti/build-slot-state st ta-props))
             style-m (cond-> (or (:style ta-props) {})
                       resize (assoc :resize (name resize)))
             extra (cond-> {}
                     rows (assoc :rows rows)
                     (seq style-m) (assoc :style style-m)
                     auto-grow? (assoc :ref sync-textarea-height!))]
         [:textarea (make-ctrl-attrs st ta-props handlers s-attrs extra)])))))
