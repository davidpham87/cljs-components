(ns cljs-components.ui.radio-group
  "Thin Reagent adapter for WAI-ARIA radio-group with roving keyboard nav."
  (:require [cljs-components.headless.radio-group :as rg]
            [cljs-components.rf.radio-group :as rf-rg]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- focus-radio!
  [group-id opt-key]
  (when (and opt-key (exists? js/document))
    (when-let [^js el (.getElementById js/document
                                       (rg/option-dom-id group-id opt-key))]
      (.focus el))))

(defn- option-input-attrs
  [slots st norm-opts opt s-attr on-select on-key props]
  (merge (style/slot-attrs slots :input s-attr)
         (rg/build-radio-attrs st norm-opts opt props)
         {:on-change #(on-select (:option/key opt))
          :on-key-down on-key}))

(defn- render-option
  [slots {gid :radio-group/id sel-k :radio-group/selected-key :as st} norm-opts
   {ok :option/key lbl :option/label desc :option/description :as opt}
   on-select on-key props]
  (let [s-attr {:data-state (if (= ok sel-k) "checked" "unchecked")}
        in-attrs (option-input-attrs slots st norm-opts opt
                                     s-attr on-select on-key props)]
    ^{:key ok}
    [:div (style/slot-attrs slots :option s-attr)
     [:input in-attrs]
     [:span (style/slot-attrs slots :indicator s-attr {:aria-hidden "true"})]
     [:label (style/slot-attrs slots :label s-attr
                               {:for (rg/option-dom-id gid ok)}) lbl]
     (when desc
       [:div (style/slot-attrs slots :description nil
                               {:id (rg/option-desc-id gid ok)}) desc])]))

(defn- render-group-feedback
  [slots gid err-first {:radio-group/keys [helper]}]
  [:<>
   (when helper
     [:div (style/slot-attrs slots :helper nil {:id (rg/helper-id gid)})
      helper])
   (when err-first
     [:div (style/slot-attrs slots :error nil
                             {:id (rg/error-id gid) :role "alert"})
      (let [{:error/keys [message]} err-first] (str message))])])

(defn- render-group-body
  [{:radio-group/keys [id errors valid?] :as st} norm-opts on-select on-key
   {:radio-group/keys [orientation legend] :as props}]
  (let [slots (style/resolve-slots props :radio-group st)
        orient (if (= :horizontal orientation) "horizontal" "vertical")
        s-attr {:data-state (if (false? valid?) "invalid" "idle")
                :data-orientation orient}]
    [:fieldset (merge (style/slot-attrs slots :root s-attr)
                      (rg/build-group-attrs st props))
     (when legend
       [:legend (style/slot-attrs slots :legend) legend])
     [:div (style/slot-attrs slots :items s-attr)
      (doall
       (map #(render-option slots st norm-opts % on-select on-key props)
            norm-opts))]
     [render-group-feedback slots id (first errors) props]]))

(defn- rf-key-handler
  [rf-id {gid :radio-group/id :as st} norm-opts props ^js e]
  (let [{:keys [prevent-default? focus-key]}
        (rg/on-key-down st norm-opts (.-key e))]
    (when prevent-default?
      (.preventDefault e)
      (rf/dispatch-sync [::rf-rg/key-down rf-id (.-key e) norm-opts props])
      (focus-radio! gid focus-key))))

(defn- radio-group-reframe
  [rf-id norm-opts {:radio-group/keys [value error] :as props}]
  (r/with-let [_ (rf/dispatch-sync [::rf-rg/init rf-id props])]
    (when (contains? props :radio-group/value)
      (rf/dispatch-sync [::rf-rg/reconcile rf-id value norm-opts props]))
    (let [raw-st (or @(rf/subscribe [::rf-rg/state rf-id])
                     (rg/init-state props))
          st (if (contains? props :radio-group/error)
               (rg/reconcile-error raw-st error)
               raw-st)
          on-sel #(rf/dispatch-sync [::rf-rg/select rf-id % norm-opts props])
          on-key #(rf-key-handler rf-id st norm-opts props %)]
      (render-group-body st norm-opts on-sel on-key props))
    (finally (rf/dispatch [::rf-rg/dispose rf-id]))))

(defn- sync-local-rg!
  [st-atom norm-opts {:radio-group/keys [value error] :as props}]
  (when (contains? props :radio-group/value)
    (let [cur @st-atom
          nxt (rg/reconcile-external cur norm-opts value)]
      (when-not (identical? cur nxt) (reset! st-atom nxt))))
  (when (contains? props :radio-group/error)
    (let [cur @st-atom
          nxt (rg/reconcile-error cur error)]
      (when-not (identical? cur nxt) (reset! st-atom nxt)))))

(defn- local-key-handler
  [st-atom norm-opts {:keys [on-change]} ^js e]
  (let [{gid :radio-group/id cur-k :radio-group/selected-key :as cur} @st-atom
        {:keys [prevent-default? focus-key state]}
        (rg/on-key-down cur norm-opts (.-key e))]
    (when prevent-default?
      (.preventDefault e)
      (reset! st-atom state)
      (when (and (not= cur-k (:radio-group/selected-key state))
                 (fn? on-change))
        (on-change (:radio-group/value state)))
      (focus-radio! gid focus-key))))

(defn- radio-group-local
  [norm-opts {:keys [on-change] :as props}]
  (r/with-let [st-atom (r/atom (rg/init-state props))]
    (sync-local-rg! st-atom norm-opts props)
    (let [on-sel (fn [k]
                   (let [nxt (swap! st-atom rg/select-key norm-opts k)]
                     (when on-change
                       (on-change (:radio-group/value nxt)))))
          on-key #(local-key-handler st-atom norm-opts props %)]
      (render-group-body @st-atom norm-opts on-sel on-key props))))

(defn radio-group
  "Renders an accessible radio group (Controlled or Re-frame via :rf/id)."
  [{:radio-group/keys [options] :keys [rf/id] :as props}]
  (let [norm-opts (rg/normalize-options options)]
    (if id
      [radio-group-reframe id norm-opts props]
      [radio-group-local norm-opts props])))
