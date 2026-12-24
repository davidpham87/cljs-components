(ns cljs-components.ui.controls
  "Thin Reagent data-driven controls-panel reusing Wave 1 text-field."
  (:require [cljs-components.headless.controls :as h-ctrl]
            [cljs-components.rf.controls :as rf-ctrl]
            [cljs-components.style.core :as style]
            [cljs-components.ui.text-input :as text-ui]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- helper-text
  [{:control/keys [helper description]}]
  (or helper description))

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
  [input-id val on-param {:keys [skin slot-mode]}
   {:control/keys [key label placeholder disabled? input-type]
    ctrl-commit :control/commit-on ctrl-slots :control/slots
    ctrl-mode :control/slot-mode in-type :input/type
    in-commit :input/commit-on :as spec}]
  (let [eff-type (or input-type in-type)
        eff-commit (or ctrl-commit in-commit)
        eff-mode (or ctrl-mode slot-mode)]
    ^{:key input-id}
    [text-ui/text-field
     (cond-> {:input/id input-id :input/label label
              :input/helper (helper-text spec) :input/placeholder placeholder
              :input/disabled? (boolean disabled?)
              :input/value (str (or val ""))
              :on-commit #(on-param key %) :skin skin}
       eff-type (assoc :input/type eff-type)
       eff-commit (assoc :input/commit-on eff-commit)
       ctrl-slots (assoc :slots ctrl-slots)
       eff-mode (assoc :slot-mode eff-mode))]))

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
  [params on-param on-reset
   {:controls/keys [id specs reset-label show-reset?] :as props}]
  (let [slots (style/resolve-slots props :controls {})
        group-id (or id "cc-controls")
        spec-vec (vec (or specs []))
        reset-lbl (or reset-label "Reset Parameters")
        show-reset? (and (if (nil? show-reset?) true show-reset?)
                         (some? on-reset))]
    [:div (style/slot-attrs slots :root)
     (map #(render-control slots group-id params on-param props %) spec-vec)
     (when show-reset?
       [:button (merge (style/slot-attrs slots :reset-btn nil {:type "button"})
                       {:on-click on-reset})
        reset-lbl])]))

(defn- sync-rf-defaults!
  [rf-id {:controls/keys [defaults] :as st}
   {prop-defaults :controls/defaults :as props}]
  (rf/dispatch-sync [::rf-ctrl/reset rf-id props])
  (when (and prop-defaults (not= prop-defaults defaults))
    (doseq [[k v] prop-defaults]
      (rf/dispatch-sync [::rf-ctrl/set-param rf-id k v props]))))

(defn- controls-reframe
  [rf-id {:keys [on-change-param on-reset] :as props}]
  (r/with-let [_ (rf/dispatch-sync [::rf-ctrl/init rf-id props])]
    (let [{:controls/keys [params] :as st}
          (or @(rf/subscribe [::rf-ctrl/state rf-id])
              (h-ctrl/init-state props))
          on-param (fn [k v]
                     (rf/dispatch-sync [::rf-ctrl/set-param rf-id k v props])
                     (when on-change-param (on-change-param k v)))
          on-reset-fn (fn []
                        (sync-rf-defaults! rf-id st props)
                        (when on-reset (on-reset)))]
      (render-panel params on-param on-reset-fn props))
    (finally (rf/dispatch [::rf-ctrl/dispose rf-id]))))

(defn- controls-local
  [{:keys [on-change-param on-reset] :controls/keys [defaults] :as props}]
  (r/with-let [st-atom (r/atom (h-ctrl/init-state props))]
    (let [on-param (fn [k v]
                     (swap! st-atom h-ctrl/set-param k v)
                     (when on-change-param (on-change-param k v)))
          on-reset-fn (fn []
                        (let [{state-defaults :controls/defaults} @st-atom
                              defs (or defaults state-defaults)]
                          (swap! st-atom assoc
                                 :controls/defaults defs
                                 :controls/params defs))
                        (when on-reset (on-reset)))]
      (let [{:controls/keys [params]} @st-atom]
        (render-panel params on-param on-reset-fn props)))))

(defn- controlled-reset-fn
  [on-param {:keys [on-reset] :controls/keys [defaults]}]
  (cond
    on-reset on-reset
    (seq defaults) (fn []
                     (doseq [[k v] defaults]
                       (on-param k v)))))

(defn controls-panel
  "Renders a data-driven controls panel (Controlled, local, or :rf/id)."
  [{rf-id :rf/id :controls/keys [params] :keys [on-change-param] :as props}]
  (cond
    rf-id
    [controls-reframe rf-id props]

    (contains? props :controls/params)
    (let [on-p (or on-change-param (fn [_ _]))
          on-r (controlled-reset-fn on-p props)]
      (render-panel params on-p on-r props))

    :else
    [controls-local props]))
