(ns cljs-components.ui.controls
  "Thin Reagent data-driven controls-panel reusing Wave 1 text-field."
  (:require [cljs-components.headless.controls :as h-ctrl]
            [cljs-components.rf.controls :as rf-ctrl]
            [cljs-components.style.core :as style]
            [cljs-components.ui.text-input :as text-ui]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- render-range
  [slots input-id val on-param spec]
  (let [{:control/keys [key label min max step unit]} spec
        st (if (some? step) step 1)
        shown (h-ctrl/format-range-value (if (some? val) val min) st unit)
        attrs (merge (style/slot-attrs slots :range nil
                                       (h-ctrl/build-range-attrs
                                        input-id val spec))
                     {:on-change (fn [^js e]
                                   (let [raw (.. e -target -value)
                                         v (h-ctrl/parse-range-value
                                            raw st min max)]
                                     (when (some? v) (on-param key v))))})]
    ^{:key input-id}
    [:div (style/slot-attrs slots :row)
     [:label (style/slot-attrs slots :label nil {:for input-id})
      [:span label]
      [:span (style/slot-attrs slots :value nil {:aria-hidden "true"}) shown]]
     [:input attrs]]))

(defn- render-toggle
  [slots input-id val on-param {:control/keys [key label] :as spec}]
  (let [attrs (merge (style/slot-attrs slots :switch nil
                                       (h-ctrl/build-toggle-attrs
                                        input-id val spec))
                     {:on-change #(on-param key (.. % -target -checked))})]
    ^{:key input-id}
    [:div (style/slot-attrs slots :row)
     [:label (style/slot-attrs slots :toggle-row nil {:for input-id})
      [:input attrs]
      [:span label]]]))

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
  [slots input-id val on-param {:control/keys [key label options disabled?]}]
  (let [lbl-id (str input-id "-label")]
    ^{:key input-id}
    [:div (style/slot-attrs slots :row)
     [:span (style/slot-attrs slots :label nil {:id lbl-id}) label]
     (into [:div (style/slot-attrs slots :choice-group nil
                                   {:role "group" :aria-labelledby lbl-id})]
           (map #(choice-btn slots key val on-param disabled? %) options))]))

(defn- render-text
  [input-id val on-param props {:control/keys [key label helper placeholder]}]
  ^{:key input-id}
  [text-ui/text-field
   {:input/id input-id
    :input/label label
    :input/helper helper
    :input/placeholder placeholder
    :input/value (str (or val ""))
    :on-change #(on-param key %)
    :skin (:skin props)}])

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
        reset-lbl (or (:controls/reset-label props) "Reset Parameters")]
    [:div (style/slot-attrs slots :root)
     (map #(render-control slots group-id params on-param props %) specs)
     (when (:controls/show-reset? props true)
       [:button (merge (style/slot-attrs slots :reset-btn nil {:type "button"})
                       {:on-click #(when on-reset (on-reset))})
        reset-lbl])]))

(defn- controls-reframe
  [rf-id props]
  (r/with-let [_ (rf/dispatch-sync [::rf-ctrl/init rf-id props])]
    (let [st (or @(rf/subscribe [::rf-ctrl/state rf-id])
                 (h-ctrl/init-state props))
          on-param (fn [k v]
                     (rf/dispatch-sync [::rf-ctrl/set-param rf-id k v props])
                     (when-let [f (:on-change-param props)] (f k v)))
          on-reset (fn []
                     (rf/dispatch-sync [::rf-ctrl/reset rf-id props])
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
                     (swap! st-atom h-ctrl/reset-params)
                     (when-let [f (:on-reset props)] (f)))]
      (render-panel (:controls/params @st-atom) on-param on-reset props))))

(defn controls-panel
  "Renders a data-driven controls panel (Controlled or :rf/id mode)."
  [props]
  (cond
    (:rf/id props)
    [controls-reframe (:rf/id props) props]

    (contains? props :controls/params)
    (render-panel (:controls/params props)
                  (or (:on-change-param props) (fn [_ _]))
                  (:on-reset props)
                  props)

    :else
    [controls-local props]))
