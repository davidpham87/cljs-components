(ns cljs-components.ui.form
  "Thin Reagent adapters for form label and accessible select."
  (:require [cljs-components.headless.select :as sel]
            [cljs-components.rf.select :as rf-sel]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(def ^:private select-prop-keys
  [:select/id :select/label :select/helper :select/error :select/value
   :select/options :select/required? :select/disabled? :select/aria-label
   :select/name :on-change :rf/id :rf/event :skin :slots :slot-mode :class])

(defn label
  "Renders a form field label. Supports (label text) and (label props & kids)."
  ([text]
   (label {} text))
  ([props & children]
   (if (map? props)
     (let [slots (style/resolve-slots props :label {})
           clean (dissoc props :skin :slots :slot-mode :class)]
       (into [:label (style/slot-attrs slots :root nil clean)] children))
     (into [label {} props] children))))

(defn- render-options
  [norm-options]
  (for [{:option/keys [dom-value label disabled?]} norm-options]
    ^{:key dom-value}
    [:option {:value dom-value :disabled disabled?} label]))

(defn- select-data-state
  [st props]
  (cond
    (:select/disabled? props) "disabled"
    (false? (:select/valid? st)) "invalid"
    :else "idle"))

(defn- select-label
  [slots id props]
  (when-let [lbl (:select/label props)]
    [:label (style/slot-attrs slots :label nil {:for id}) lbl
     (when (:select/required? props)
       [:span {:aria-hidden "true"} " *"])]))

(defn- render-select-body
  [st norm-opts on-chg props]
  (let [slots (style/resolve-slots props :select st)
        err-first (first (:select/errors st))
        s-state {:data-state (select-data-state st props)}
        id (:select/id st)
        extras (apply dissoc props select-prop-keys)
        in-attrs (merge extras (style/slot-attrs slots :input s-state)
                        (sel/build-select-attrs st norm-opts props)
                        {:on-change on-chg})]
    [:div (style/slot-attrs slots :root s-state)
     (select-label slots id props)
     (when-let [help (:select/helper props)]
       [:div (style/slot-attrs slots :helper nil {:id (sel/helper-id id)})
        help])
     (into [:select in-attrs] (render-options norm-opts))
     (when err-first
       [:div (style/slot-attrs slots :error nil
                               {:id (sel/error-id id) :role "alert"})
        (str (:error/message err-first))])]))

(defn- select-reframe
  [rf-id norm-opts props]
  (r/with-let [_ (rf/dispatch-sync [::rf-sel/init rf-id props])]
    (when (contains? props :select/value)
      (rf/dispatch-sync [::rf-sel/reconcile rf-id (:select/value props) props]))
    (let [raw-st (or @(rf/subscribe [::rf-sel/state rf-id])
                     (sel/init-state props))
          st (if (contains? props :select/error)
               (sel/reconcile-error raw-st (:select/error props))
               raw-st)
          on-chg #(rf/dispatch-sync
                   [::rf-sel/change rf-id (.. % -target -value)
                    norm-opts props])]
      (render-select-body st norm-opts on-chg props))
    (finally (rf/dispatch [::rf-sel/dispose rf-id]))))

(defn- sync-local-select!
  [st-atom props]
  (when (contains? props :select/value)
    (let [cur @st-atom
          nxt (sel/reconcile-external cur (:select/value props))]
      (when-not (identical? cur nxt) (reset! st-atom nxt))))
  (when (contains? props :select/error)
    (let [cur @st-atom
          nxt (sel/reconcile-error cur (:select/error props))]
      (when-not (identical? cur nxt) (reset! st-atom nxt)))))

(defn- select-local
  [norm-opts props]
  (r/with-let [st-atom (r/atom (sel/init-state props))]
    (sync-local-select! st-atom props)
    (let [on-chg (fn [^js e]
                   (let [nxt (sel/on-change @st-atom
                                            (.. e -target -value) norm-opts)]
                     (reset! st-atom nxt)
                     (when-let [f (:on-change props)]
                       (f (:select/value nxt)))))]
      (render-select-body @st-atom norm-opts on-chg props))))

(defn select
  "Renders an accessible <select> supporting Controlled and Re-frame modes."
  [props]
  (let [norm-opts (sel/normalize-options (:select/options props))]
    (if-let [rf-id (:rf/id props)]
      [select-reframe rf-id norm-opts props]
      [select-local norm-opts props])))
