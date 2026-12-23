(ns cljs-components.ui.controls
  "Thin Reagent data-driven controls-panel reusing Wave 1 text-field."
  (:require [cljs-components.headless.controls :as h-ctrl]
            [cljs-components.rf.controls :as rf-ctrl]
            [cljs-components.style.core :as style]
            [cljs-components.ui.text-input :as text-ui]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- helper-text
  [spec]
  (or (:control/helper spec) (:control/description spec)))

(defn- helper-id
  [input-id]
  (str input-id "-helper"))

(defn- render-helper
  [slots input-id spec]
  (when-let [txt (helper-text spec)]
    [:div (style/slot-attrs slots :helper nil {:id (helper-id input-id)})
     txt]))

(defn- described-by-attr
  [input-id spec]
  (when (helper-text spec)
    {:aria-describedby (helper-id input-id)}))

(defn- render-range
  [slots input-id val on-param spec]
  (let [{:control/keys [key label min max step unit]} spec
        st (if (some? step) step 1)
        cur (h-ctrl/clamp-range-val val spec)
        shown (h-ctrl/format-range-value cur st unit)
        base (merge (h-ctrl/build-range-attrs input-id val spec)
                    (described-by-attr input-id spec))
        on-chg (fn [^js e]
                 (when-let [v (h-ctrl/parse-range-value
                               (.. e -target -value) st min max)]
                   (on-param key v)))]
    ^{:key input-id}
    [:div (style/slot-attrs slots :row)
     [:label (style/slot-attrs slots :label nil {:for input-id})
      [:span label]
      [:span (style/slot-attrs slots :value nil {:aria-hidden "true"}) shown]]
     [:input (merge (style/slot-attrs slots :range nil base)
                    {:on-change on-chg})]
     (render-helper slots input-id spec)]))

(defn- render-toggle
  [slots input-id val on-param {:control/keys [key label] :as spec}]
  (let [base (merge (h-ctrl/build-toggle-attrs input-id val spec)
                    (described-by-attr input-id spec))
        attrs (merge (style/slot-attrs slots :switch nil base)
                     {:on-change #(on-param key (.. % -target -checked))})]
    ^{:key input-id}
    [:div (style/slot-attrs slots :row)
     [:label (style/slot-attrs slots :toggle-row nil {:for input-id})
      [:input attrs]
      [:span label]]
     (render-helper slots input-id spec)]))

(defn- choice-btn
  [slots key current-val on-param disabled? opt]
  (let [{:keys [value label]} (h-ctrl/normalize-option opt)
        attrs (merge (style/slot-attrs slots :choice-btn nil
                                       (h-ctrl/build-choice-btn-attrs
                                        current-val value disabled?))
                     {:on-click #(on-param key value)})]
    ^{:key (str value)}
    [:button attrs label]))

(defn- render-choice
  [slots input-id val on-param
   {:control/keys [key label options disabled?] :as spec}]
  (let [lbl-id (str input-id "-label")
        grp-attrs (merge {:role "group" :aria-labelledby lbl-id}
                         (described-by-attr input-id spec))]
    ^{:key input-id}
    [:div (style/slot-attrs slots :row)
     [:span (style/slot-attrs slots :label nil {:id lbl-id}) label]
     (into [:div (style/slot-attrs slots :choice-group nil grp-attrs)]
           (map #(choice-btn slots key val on-param disabled? %) options))
     (render-helper slots input-id spec)]))

(defn- render-text
  [input-id val on-param props spec]
  (let [{:control/keys [key label placeholder disabled?]} spec
        in-type (or (:control/input-type spec) (:input/type spec))
        commit-on (or (:control/commit-on spec) (:input/commit-on spec))
        s-mode (or (:control/slot-mode spec) (:slot-mode props))]
    ^{:key input-id}
    [text-ui/text-field
     (cond-> {:input/id input-id
              :input/label label
              :input/helper (helper-text spec)
              :input/placeholder placeholder
              :input/disabled? (boolean disabled?)
              :input/value (str (or val ""))
              :on-commit #(on-param key %)
              :skin (:skin props)}
       in-type (assoc :input/type in-type)
       commit-on (assoc :input/commit-on commit-on)
       (:control/slots spec) (assoc :slots (:control/slots spec))
       s-mode (assoc :slot-mode s-mode))]))

(defn- render-control
  [slots group-id params on-param props {:control/keys [key type] :as spec}]
  (let [val (get params key)
        input-id (h-ctrl/control-dom-id group-id key)]
    (case type
      :range (render-range slots input-id val on-param spec)
      :toggle (render-toggle slots input-id val on-param spec)
      :choice (render-choice slots input-id val on-param spec)
      :text (render-text input-id val on-param props spec)
      nil)))

(defn- render-panel
  [params on-param on-reset props]
  (let [slots (style/resolve-slots props :controls {})
        group-id (or (:controls/id props) "cc-controls")
        specs (vec (or (:controls/specs props) []))
        reset-lbl (or (:controls/reset-label props) "Reset Parameters")
        show-reset? (and (:controls/show-reset? props true) (some? on-reset))]
    [:div (style/slot-attrs slots :root)
     (map #(render-control slots group-id params on-param props %) specs)
     (when show-reset?
       [:button (merge (style/slot-attrs slots :reset-btn nil {:type "button"})
                       {:on-click on-reset})
        reset-lbl])]))

(defn- sync-rf-defaults!
  [rf-id st props]
  (rf/dispatch-sync [::rf-ctrl/reset rf-id props])
  (let [fresh (:controls/defaults props)]
    (when (and fresh (not= fresh (:controls/defaults st)))
      (doseq [[k v] fresh]
        (rf/dispatch-sync [::rf-ctrl/set-param rf-id k v props])))))

(defn- controls-reframe
  [rf-id props]
  (r/with-let [_ (rf/dispatch-sync [::rf-ctrl/init rf-id props])]
    (let [st (or @(rf/subscribe [::rf-ctrl/state rf-id])
                 (h-ctrl/init-state props))
          on-param (fn [k v]
                     (rf/dispatch-sync [::rf-ctrl/set-param rf-id k v props])
                     (when-let [f (:on-change-param props)] (f k v)))
          on-reset (fn []
                     (sync-rf-defaults! rf-id st props)
                     (when-let [f (:on-reset props)] (f)))]
      (render-panel (:controls/params st) on-param on-reset props))
    (finally (rf/dispatch [::rf-ctrl/dispose rf-id]))))

(defn- controls-local
  [props]
  (r/with-let [st-atom (r/atom (h-ctrl/init-state props))]
    (let [on-param (fn [k v]
                     (swap! st-atom h-ctrl/set-param k v)
                     (when-let [f (:on-change-param props)] (f k v)))
          on-reset (fn []
                     (let [defs (or (:controls/defaults props)
                                    (:controls/defaults @st-atom))]
                       (swap! st-atom assoc
                              :controls/defaults defs
                              :controls/params defs))
                     (when-let [f (:on-reset props)] (f)))]
      (render-panel (:controls/params @st-atom) on-param on-reset props))))

(defn- controlled-reset-fn
  [on-param props]
  (let [on-r (:on-reset props)
        defs (:controls/defaults props)]
    (cond
      on-r on-r
      (seq defs) (fn []
                   (doseq [[k v] defs]
                     (on-param k v))))))

(defn controls-panel
  "Renders a data-driven controls panel (Controlled, local, or :rf/id)."
  [props]
  (cond
    (:rf/id props)
    [controls-reframe (:rf/id props) props]

    (contains? props :controls/params)
    (let [on-p (or (:on-change-param props) (fn [_ _]))
          on-r (controlled-reset-fn on-p props)]
      (render-panel (:controls/params props) on-p on-r props))

    :else
    [controls-local props]))
