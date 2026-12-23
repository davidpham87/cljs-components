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
  [slots st norm-opts opt on-select on-key props]
  (let [gid (:radio-group/id st)
        ok (:option/key opt)
        sel? (= ok (:radio-group/selected-key st))
        s-attr {:data-state (if sel? "checked" "unchecked")}
        in-attrs (option-input-attrs slots st norm-opts opt
                                     s-attr on-select on-key props)]
    ^{:key ok}
    [:div (style/slot-attrs slots :option s-attr)
     [:input in-attrs]
     [:span (style/slot-attrs slots :indicator s-attr {:aria-hidden "true"})]
     [:label (style/slot-attrs slots :label s-attr
                               {:for (rg/option-dom-id gid ok)})
      (:option/label opt)]
     (when-let [desc (:option/description opt)]
       [:div (style/slot-attrs slots :description nil
                               {:id (rg/option-desc-id gid ok)}) desc])]))

(defn- render-group-feedback
  [slots gid err-first props]
  [:<>
   (when-let [help (:radio-group/helper props)]
     [:div (style/slot-attrs slots :helper nil {:id (rg/helper-id gid)})
      help])
   (when err-first
     [:div (style/slot-attrs slots :error nil
                             {:id (rg/error-id gid) :role "alert"})
      (str (:error/message err-first))])])

(defn- render-group-body
  [st norm-opts on-select on-key props]
  (let [slots (style/resolve-slots props :radio-group st)
        gid (:radio-group/id st)
        err-first (first (:radio-group/errors st))
        orient (if (= :horizontal (:radio-group/orientation props))
                 "horizontal" "vertical")
        s-attr {:data-state (if (false? (:radio-group/valid? st))
                              "invalid" "idle")
                :data-orientation orient}]
    [:fieldset (merge (style/slot-attrs slots :root s-attr)
                      (rg/build-group-attrs st props))
     (when-let [legend (:radio-group/legend props)]
       [:legend (style/slot-attrs slots :legend) legend])
     [:div (style/slot-attrs slots :items s-attr)
      (doall
       (map #(render-option slots st norm-opts % on-select on-key props)
            norm-opts))]
     [render-group-feedback slots gid err-first props]]))

(defn- rf-key-handler
  [rf-id st norm-opts props ^js e]
  (let [res (rg/on-key-down st norm-opts (.-key e))]
    (when (:prevent-default? res)
      (.preventDefault e)
      (rf/dispatch-sync [::rf-rg/key-down rf-id (.-key e) norm-opts props])
      (focus-radio! (:radio-group/id st) (:focus-key res)))))

(defn- radio-group-reframe
  [rf-id norm-opts props]
  (r/with-let [_ (rf/dispatch-sync [::rf-rg/init rf-id props])]
    (when (contains? props :radio-group/value)
      (rf/dispatch-sync [::rf-rg/reconcile rf-id
                         (:radio-group/value props) norm-opts props]))
    (let [raw-st (or @(rf/subscribe [::rf-rg/state rf-id])
                     (rg/init-state props))
          st (if (contains? props :radio-group/error)
               (rg/reconcile-error raw-st (:radio-group/error props))
               raw-st)
          on-sel #(rf/dispatch-sync [::rf-rg/select rf-id % norm-opts props])
          on-key #(rf-key-handler rf-id st norm-opts props %)]
      (render-group-body st norm-opts on-sel on-key props))
    (finally (rf/dispatch [::rf-rg/dispose rf-id]))))

(defn- sync-local-rg!
  [st-atom norm-opts props]
  (when (contains? props :radio-group/value)
    (let [cur @st-atom
          nxt (rg/reconcile-external cur norm-opts
                                     (:radio-group/value props))]
      (when-not (identical? cur nxt) (reset! st-atom nxt))))
  (when (contains? props :radio-group/error)
    (let [cur @st-atom
          nxt (rg/reconcile-error cur (:radio-group/error props))]
      (when-not (identical? cur nxt) (reset! st-atom nxt)))))

(defn- local-key-handler
  [st-atom norm-opts props ^js e]
  (let [cur @st-atom
        res (rg/on-key-down cur norm-opts (.-key e))]
    (when (:prevent-default? res)
      (.preventDefault e)
      (reset! st-atom (:state res))
      (when (and (not= (:radio-group/selected-key cur)
                       (:radio-group/selected-key (:state res)))
                 (fn? (:on-change props)))
        ((:on-change props) (:radio-group/value (:state res))))
      (focus-radio! (:radio-group/id cur) (:focus-key res)))))

(defn- radio-group-local
  [norm-opts props]
  (r/with-let [st-atom (r/atom (rg/init-state props))]
    (sync-local-rg! st-atom norm-opts props)
    (let [on-sel (fn [k]
                   (let [nxt (swap! st-atom rg/select-key norm-opts k)]
                     (when-let [f (:on-change props)]
                       (f (:radio-group/value nxt)))))
          on-key #(local-key-handler st-atom norm-opts props %)]
      (render-group-body @st-atom norm-opts on-sel on-key props))))

(defn radio-group
  "Renders an accessible radio group (Controlled or Re-frame via :rf/id)."
  [props]
  (let [norm-opts (rg/normalize-options (:radio-group/options props))]
    (if-let [rf-id (:rf/id props)]
      [radio-group-reframe rf-id norm-opts props]
      [radio-group-local norm-opts props])))
