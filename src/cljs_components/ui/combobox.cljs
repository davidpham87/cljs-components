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
  [{:keys [on-select rf/event]} ^js dom-evt [kind a]]
  (case kind
    :fx/prevent-default (when dom-evt (.preventDefault dom-evt))
    :fx/emit-select (do (when on-select (on-select a))
                        (when event (rf/dispatch (conj event a))))
    :fx/focus-input (focus-by-id! a)
    nil))

(defn- apply-local!
  [st-atom props dom-evt {:keys [state effects]}]
  (reset! st-atom state)
  (doseq [fx effects]
    (run-local-fx! props dom-evt fx)))

(defn- rf-key-down!
  [rf-id options props ^js e]
  (let [ke (ui-ti/dom-key-event e)]
    (rf/dispatch-sync [::rf-cb/key-down rf-id ke options props e])))

(defn- rf-handlers
  [rf-id options {:keys [on-change] :as props}]
  {:on-change #(let [v (.. % -target -value)]
                 (rf/dispatch-sync [::rf-cb/change rf-id v options props])
                 (when on-change (on-change v)))
   :on-comp-start #(rf/dispatch-sync [::rf-cb/composition-start rf-id props])
   :on-comp-end #(rf/dispatch-sync
                  [::rf-cb/composition-end rf-id
                   (.. % -target -value) options props])
   :on-focus #(rf/dispatch-sync [::rf-cb/focus rf-id options props])
   :on-blur #(rf/dispatch-sync [::rf-cb/blur rf-id options props])
   :on-key-down #(rf-key-down! rf-id options props %)
   :on-toggle #(rf/dispatch-sync [::rf-cb/toggle rf-id options props])
   :on-clear #(rf/dispatch-sync [::rf-cb/clear rf-id props])
   :on-select #(rf/dispatch-sync [::rf-cb/select rf-id % props])})

(defn- toggle-local!
  [st-atom options {:combobox/keys [filter-fn]}]
  (swap! st-atom
         (fn [{:combobox/keys [open?] :as s}]
           (if open?
             (cb/close-listbox s)
             (cb/open-listbox s options :first filter-fn)))))

(defn- local-change!
  [st-atom options {:keys [on-change] :as props} ^js e]
  (let [v (.. e -target -value)]
    (apply-local! st-atom props e (cb/on-input-change @st-atom v options props))
    (when on-change (on-change v))))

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
  [slots st {:option/keys [id disabled? label] :as opt} on-select]
  (let [attrs (merge (style/slot-attrs slots :option nil
                                       (cb/build-option-attrs st opt))
                     {:on-mouse-down #(.preventDefault %)
                      :on-click #(when-not (boolean disabled?)
                                   (on-select opt))})]
    ^{:key id}
    [:li attrs label]))

(defn- control-buttons
  [slots {:input/keys [draft] :combobox/keys [open?]}
   {:combobox/keys [clearable? disabled?]} {:keys [on-clear on-toggle]}]
  [:<>
   (when (and clearable? (seq draft) (not disabled?))
     [:button (style/slot-attrs slots :clear-btn nil
                                {:type "button"
                                 :aria-label "Clear selection"
                                 :on-mouse-down #(.preventDefault %)
                                 :on-click on-clear})
      "×"])
   [:button (style/slot-attrs slots :toggle-btn nil
                              {:type "button"
                               :tab-index -1
                               :aria-label "Toggle options"
                               :aria-expanded (boolean open?)
                               :disabled (boolean disabled?)
                               :on-mouse-down #(.preventDefault %)
                               :on-click on-toggle})
    "▾"]])

(defn- render-control
  [slots st props
   {:keys [on-change on-comp-start on-comp-end on-focus on-blur on-key-down]
    :as handlers}]
  (let [in-attrs (merge (style/slot-attrs slots :input nil
                                          (cb/build-input-attrs st props))
                        {:on-change on-change
                         :on-composition-start on-comp-start
                         :on-composition-end on-comp-end
                         :on-focus on-focus
                         :on-blur on-blur
                         :on-key-down on-key-down})]
    [:div (style/slot-attrs slots :control)
     [:input in-attrs]
     (control-buttons slots st props handlers)]))

(defn- render-listbox
  [slots st {:combobox/keys [empty-text] :as props} filt on-select]
  [:ul (style/slot-attrs slots :listbox nil
                         (cb/build-listbox-attrs st props))
   (if (seq filt)
     (map #(render-option slots st % on-select) filt)
     [:li (style/slot-attrs slots :empty nil {:role "presentation"})
      (or empty-text "No matching options")])])

(defn- render-combobox
  [{:input/keys [id draft valid? errors] :combobox/keys [open?] :as st}
   options {:combobox/keys [filter-fn label] :as props}
   {:keys [on-select] :as handlers}]
  (let [slots (style/resolve-slots props :combobox st)
        norm (cb/normalize-options id options)
        filt (cb/filter-options norm draft filter-fn)
        ds {:data-state (if open? "open" "closed")}]
    [:div (style/slot-attrs slots :root ds)
     (when label
       [:label (style/slot-attrs slots :label nil
                                 {:id (cb/label-id id) :for id})
        label])
     (render-control slots st props handlers)
     (render-listbox slots st props filt on-select)
     (when (and (not valid?) (seq errors))
       (let [{:error/keys [message]} (first errors)]
         [:div (style/slot-attrs slots :error nil
                                 {:id (cb/error-id id) :role "alert"})
          (str message)]))]))


(defn- combobox-reframe
  [rf-id options {:combobox/keys [value] :as props}]
  (r/with-let [_ (rf/dispatch-sync [::rf-cb/init rf-id props])]
    (when (contains? props :combobox/value)
      (rf/dispatch-sync
       [::rf-cb/reconcile rf-id value options props]))
    (let [st (or @(rf/subscribe [::rf-cb/state rf-id])
                 (cb/init-state props))]
      (render-combobox st options props (rf-handlers rf-id options props)))
    (finally (rf/dispatch [::rf-cb/dispose rf-id]))))

(defn- combobox-local
  [options {:combobox/keys [value] :as props}]
  (r/with-let [st-atom (r/atom (cb/init-state props))]
    (when (contains? props :combobox/value)
      (let [cur @st-atom
            nxt (cb/reconcile-external cur value options)]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (render-combobox @st-atom options props
                     (local-handlers st-atom options props))))

(defn combobox
  "Renders an IME-safe combobox in Controlled or Re-frame mode."
  [{:combobox/keys [options] rf-id :rf/id :as props}]
  (let [opts-vec (vec (or options []))]
    (if rf-id
      [combobox-reframe rf-id opts-vec props]
      [combobox-local opts-vec props])))
