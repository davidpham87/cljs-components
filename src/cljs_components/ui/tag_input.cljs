(ns cljs-components.ui.tag-input
  "Thin Reagent adapter for accessible chip/tag input with suggestions."
  (:require [cljs-components.headless.tag-input :as ti]
            [cljs-components.rf.tag-input :as rf-ti]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- render-chip
  [slots idx tag on-remove props]
  ^{:key (str idx "-" tag)}
  [:li (style/slot-attrs slots :tag)
   [:span (style/slot-attrs slots :tag-label) tag]
   [:button (merge (style/slot-attrs slots :remove-btn)
                   (ti/build-remove-attrs tag props)
                   {:on-click #(on-remove idx)})
    "×"]])

(defn- render-suggestions
  [slots st on-add props]
  (let [items (ti/filtered-suggestions st (:tag-input/suggestions props))]
    (when (and (seq (:tag-input/suggestions props)) (seq items))
      [:ul (style/slot-attrs slots :suggestions)
       (for [s items]
         ^{:key s}
         [:li
          [:button (style/slot-attrs slots :suggestion nil
                                     {:type "button"
                                      :on-click #(on-add s)})
           s]])])))

(defn- render-feedback
  [slots st]
  (let [id (:tag-input/id st)
        err (first (:tag-input/errors st))]
    [:<>
     (when err
       [:div (style/slot-attrs slots :error nil
                               {:id (ti/error-id id) :role "alert"})
        (str (:error/message err))])
     [:span (style/slot-attrs slots :status nil
                              {:id (ti/status-id id)
                               :role "status"
                               :aria-live "polite"})
      (:tag-input/announcement st)]]))

(defn- tag-input-data-state
  [st props]
  (cond (:tag-input/disabled? props) "disabled"
        (false? (:tag-input/valid? st)) "invalid"
        :else "idle"))

(defn- render-body
  [st on-draft on-add on-remove on-key props]
  (let [slots (style/resolve-slots props :tag-input st)
        id (:tag-input/id st)
        s-attr {:data-state (tag-input-data-state st props)}]
    [:div (style/slot-attrs slots :root s-attr)
     (when-let [lbl (:tag-input/label props)]
       [:label (style/slot-attrs slots :label s-attr {:for id}) lbl])
     [:div (style/slot-attrs slots :control s-attr)
      [:ul (style/slot-attrs slots :list)
       (doall (map-indexed #(render-chip slots %1 %2 on-remove props)
                           (:tag-input/tags st)))]
      [:input (merge (style/slot-attrs slots :input s-attr)
                     (ti/build-input-attrs st props)
                     {:on-change #(on-draft (.. % -target -value))
                      :on-key-down on-key})]]
     [render-suggestions slots st on-add props]
     [render-feedback slots st]]))

(defn- ime-composing?
  [^js e]
  (or (boolean (.-isComposing e)) (= 229 (.-keyCode e))))

(defn- rf-key-fn
  [rf-id st props ^js e]
  (when-not (ime-composing? e)
    (let [res (ti/on-key-down st (.-key e) props)]
      (when (:prevent-default? res) (.preventDefault e))
      (when (or (:prevent-default? res) (:changed? res))
        (rf/dispatch-sync [::rf-ti/key-down rf-id (.-key e) props])))))

(defn- tag-input-reframe
  [rf-id props]
  (r/with-let [_ (rf/dispatch-sync [::rf-ti/init rf-id props])]
    (when (contains? props :tag-input/tags)
      (rf/dispatch-sync [::rf-ti/reconcile rf-id
                         (:tag-input/tags props) props]))
    (let [st (or @(rf/subscribe [::rf-ti/state rf-id]) (ti/init-state props))
          on-draft #(rf/dispatch-sync [::rf-ti/set-draft rf-id % props])
          on-add #(rf/dispatch-sync [::rf-ti/add rf-id % props])
          on-rem #(rf/dispatch-sync [::rf-ti/remove rf-id % props])
          on-key #(rf-key-fn rf-id st props %)]
      (render-body st on-draft on-add on-rem on-key props))
    (finally (rf/dispatch [::rf-ti/dispose rf-id]))))

(defn- local-key-fn
  [st-atom notify props ^js e]
  (when-not (ime-composing? e)
    (let [old @st-atom
          res (ti/on-key-down old (.-key e) props)]
      (when (:prevent-default? res) (.preventDefault e))
      (when (or (:prevent-default? res) (:changed? res))
        (reset! st-atom (:state res))
        (notify old (:state res))))))

(defn- local-handlers
  [st-atom props]
  (let [notify (fn [old-st nxt]
                 (when (and (not= (:tag-input/tags old-st)
                                  (:tag-input/tags nxt))
                            (fn? (:on-change props)))
                   ((:on-change props) (:tag-input/tags nxt))))]
    {:on-draft #(swap! st-atom ti/set-draft %)
     :on-add #(let [old @st-atom]
                (notify old (swap! st-atom ti/add-tag % props)))
     :on-rem #(let [old @st-atom]
                (notify old (swap! st-atom ti/remove-tag %)))
     :on-key #(local-key-fn st-atom notify props %)}))

(defn- tag-input-local
  [props]
  (r/with-let [st-atom (r/atom (ti/init-state props))]
    (when (contains? props :tag-input/tags)
      (let [cur @st-atom
            nxt (ti/reconcile-external cur (:tag-input/tags props))]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (let [{:keys [on-draft on-add on-rem on-key]}
          (local-handlers st-atom props)]
      (render-body @st-atom on-draft on-add on-rem on-key props))))

(defn tag-input
  "Renders an accessible tag input (Controlled or Re-frame via :rf/id)."
  [props]
  (if-let [rf-id (:rf/id props)]
    [tag-input-reframe rf-id props]
    [tag-input-local props]))
