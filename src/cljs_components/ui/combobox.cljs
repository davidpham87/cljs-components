(ns cljs-components.ui.combobox
  "Thin Reagent IME-safe combobox adapter composing headless.combobox."
  (:require [cljs-components.headless.combobox :as cb]
            [cljs-components.rf.combobox :as rf-cb]
            [cljs-components.style.core :as style]
            [cljs-components.ui.text-input :as ui-ti]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- focus-by-id!
  [dom-id]
  (when (and dom-id (exists? js/document))
    (when-let [el (.getElementById js/document dom-id)]
      (when (fn? (.-focus el)) (.focus el)))))

(defn- run-local-fx!
  [props ^js dom-evt [kind a]]
  (case kind
    :fx/prevent-default (when dom-evt (.preventDefault dom-evt))
    :fx/emit-select (do (when-let [f (:on-select props)] (f a))
                        (when-let [ev (:rf/event props)]
                          (rf/dispatch (conj ev a))))
    :fx/focus-input (focus-by-id! a)
    nil))

(defn- apply-local!
  [st-atom props dom-evt {:keys [state effects]}]
  (reset! st-atom state)
  (doseq [fx effects]
    (run-local-fx! props dom-evt fx)))

(defn- rf-key-down!
  [rf-id st options props ^js e]
  (let [ke (ui-ti/dom-key-event e)
        res (cb/on-key-down st ke options props)]
    (when (some #(= :fx/prevent-default (first %)) (:effects res))
      (.preventDefault e))
    (rf/dispatch-sync [::rf-cb/key-down rf-id ke options props])))

(defn- rf-handlers
  [rf-id st options props]
  {:on-change #(let [v (.. % -target -value)]
                 (rf/dispatch-sync [::rf-cb/change rf-id v options props])
                 (when-let [f (:on-change props)] (f v)))
   :on-comp-start #(rf/dispatch-sync [::rf-cb/composition-start rf-id props])
   :on-comp-end #(rf/dispatch-sync
                  [::rf-cb/composition-end rf-id
                   (.. % -target -value) options props])
   :on-focus #(rf/dispatch-sync [::rf-cb/focus rf-id options props])
   :on-blur #(rf/dispatch-sync [::rf-cb/blur rf-id options props])
   :on-key-down #(rf-key-down! rf-id st options props %)
   :on-toggle #(rf/dispatch-sync [::rf-cb/toggle rf-id options props])
   :on-clear #(rf/dispatch-sync [::rf-cb/clear rf-id props])
   :on-select #(rf/dispatch-sync [::rf-cb/select rf-id % props])})

(defn- toggle-local!
  [st-atom options props]
  (swap! st-atom
         (fn [s]
           (if (:combobox/open? s)
             (cb/close-listbox s)
             (cb/open-listbox s options :first (:combobox/filter-fn props))))))

(defn- local-change!
  [st-atom options props ^js e]
  (let [v (.. e -target -value)]
    (apply-local! st-atom props e (cb/on-input-change @st-atom v options props))
    (when-let [f (:on-change props)] (f v))))

(defn- local-handlers
  [st-atom options props]
  {:on-change #(local-change! st-atom options props %)
   :on-comp-start #(swap! st-atom cb/on-composition-start)
   :on-comp-end #(apply-local! st-atom props %
                               (cb/on-composition-end
                                @st-atom (.. % -target -value) options props))
   :on-focus #(swap! st-atom cb/on-focus options props)
   :on-blur #(apply-local! st-atom props nil
                           (cb/on-blur @st-atom options props))
   :on-key-down #(apply-local! st-atom props %
                               (cb/on-key-down @st-atom
                                               (ui-ti/dom-key-event %)
                                               options props))
   :on-toggle #(toggle-local! st-atom options props)
   :on-clear #(apply-local! st-atom props nil (cb/clear @st-atom))
   :on-select #(apply-local! st-atom props nil
                             (cb/select-option @st-atom %))})

(defn- render-option
  [slots st opt on-select]
  (let [dis? (boolean (:option/disabled? opt))
        attrs (merge (style/slot-attrs slots :option nil
                                       (cb/build-option-attrs st opt))
                     {:on-mouse-down #(.preventDefault %)
                      :on-click #(when-not dis? (on-select opt))})]
    ^{:key (:option/id opt)}
    [:li attrs (:option/label opt)]))

(defn- control-buttons
  [slots st props handlers]
  [:<>
   (when (and (:combobox/clearable? props) (seq (:input/draft st))
              (not (:combobox/disabled? props)))
     [:button (style/slot-attrs slots :clear-btn nil
                                {:type "button"
                                 :aria-label "Clear selection"
                                 :on-mouse-down #(.preventDefault %)
                                 :on-click (:on-clear handlers)})
      "×"])
   [:button (style/slot-attrs slots :toggle-btn nil
                              {:type "button"
                               :tab-index -1
                               :aria-label "Toggle options"
                               :aria-expanded (boolean (:combobox/open? st))
                               :disabled (boolean (:combobox/disabled? props))
                               :on-mouse-down #(.preventDefault %)
                               :on-click (:on-toggle handlers)})
    "▾"]])

(defn- render-control
  [slots st props handlers]
  (let [in-attrs (merge (style/slot-attrs slots :input nil
                                          (cb/build-input-attrs st props))
                        {:on-change (:on-change handlers)
                         :on-composition-start (:on-comp-start handlers)
                         :on-composition-end (:on-comp-end handlers)
                         :on-focus (:on-focus handlers)
                         :on-blur (:on-blur handlers)
                         :on-key-down (:on-key-down handlers)})]
    [:div (style/slot-attrs slots :control)
     [:input in-attrs]
     (control-buttons slots st props handlers)]))

(defn- render-listbox
  [slots st props filt on-select]
  [:ul (style/slot-attrs slots :listbox nil
                         (cb/build-listbox-attrs st props))
   (if (seq filt)
     (map #(render-option slots st % on-select) filt)
     [:li (style/slot-attrs slots :empty nil {:role "presentation"})
      (or (:combobox/empty-text props) "No matching options")])])

(defn- render-combobox
  [st options props handlers]
  (let [slots (style/resolve-slots props :combobox st)
        norm (cb/normalize-options (:input/id st) options)
        filt (cb/filter-options norm (:input/draft st)
                                (:combobox/filter-fn props))
        ds {:data-state (if (:combobox/open? st) "open" "closed")}]
    [:div (style/slot-attrs slots :root ds)
     (when-let [lbl (:combobox/label props)]
       [:label (style/slot-attrs slots :label nil
                                 {:id (cb/label-id (:input/id st))
                                  :for (:input/id st)})
        lbl])
     (render-control slots st props handlers)
     (render-listbox slots st props filt (:on-select handlers))
     (when (and (not (:input/valid? st)) (seq (:input/errors st)))
       [:div (style/slot-attrs slots :error nil
                               {:id (cb/error-id (:input/id st))
                                :role "alert"})
        (str (:error/message (first (:input/errors st))))])]))

(defn- combobox-reframe
  [rf-id options props]
  (r/with-let [_ (rf/dispatch-sync [::rf-cb/init rf-id props])]
    (when (contains? props :combobox/value)
      (rf/dispatch-sync
       [::rf-cb/reconcile rf-id (:combobox/value props) options props]))
    (let [st (or @(rf/subscribe [::rf-cb/state rf-id])
                 (cb/init-state props))]
      (render-combobox st options props (rf-handlers rf-id st options props)))
    (finally (rf/dispatch [::rf-cb/dispose rf-id]))))

(defn- combobox-local
  [options props]
  (r/with-let [st-atom (r/atom (cb/init-state props))]
    (when (contains? props :combobox/value)
      (let [cur @st-atom
            nxt (cb/reconcile-external cur (:combobox/value props) options)]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (render-combobox @st-atom options props
                     (local-handlers st-atom options props))))

(defn combobox
  "Renders an IME-safe combobox in Controlled or Re-frame mode."
  [props]
  (let [options (vec (or (:combobox/options props) []))]
    (if-let [rf-id (:rf/id props)]
      [combobox-reframe rf-id options props]
      [combobox-local options props])))
