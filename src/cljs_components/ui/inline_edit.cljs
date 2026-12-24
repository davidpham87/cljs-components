(ns cljs-components.ui.inline-edit
  "Thin Reagent adapter for inline-edit with Escape/Enter and focus restore."
  (:require [cljs-components.headless.inline-edit :as ie]
            [cljs-components.headless.text-input :as ti]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- restore-focus!
  [trigger-ref]
  (when (and trigger-ref (exists? js/requestAnimationFrame))
    (js/requestAnimationFrame
     #(when-let [^js el @trigger-ref] (.focus el)))))

(defn- emit-commit!
  [props val]
  (when-let [f (:on-commit props)] (f val))
  (when-let [ev (:rf/event props)] (rf/dispatch (conj ev val))))

(defn- run-commit!
  [st-atom trigger-ref props]
  (let [res (ie/commit-edit @st-atom props)]
    (reset! st-atom (:state res))
    (when (:committed? res)
      (emit-commit! props (:value res))
      (restore-focus! trigger-ref))))

(defn- run-cancel!
  [st-atom trigger-ref props]
  (swap! st-atom ie/cancel-edit props)
  (when-let [f (:on-cancel props)] (f))
  (restore-focus! trigger-ref))

(defn- edit-key-handler
  [st-atom trigger-ref props ^js e]
  (let [composing? (or (boolean (.-isComposing e))
                       (= 229 (.-keyCode e)))]
    (when-not composing?
      (case (.-key e)
        "Enter" (do (.preventDefault e)
                    (run-commit! st-atom trigger-ref props))
        "Escape" (do (.preventDefault e)
                     (run-cancel! st-atom trigger-ref props))
        nil))))

(defn- render-edit-actions
  [slots st-atom trigger-ref
   {:inline-edit/keys [save-label cancel-label] :as props}]
  [:div (style/slot-attrs slots :actions)
   [:button (style/slot-attrs slots :save-btn nil
                              {:type "button"
                               :on-click #(run-commit! st-atom trigger-ref
                                                       props)})
    (or save-label "Save")]
   [:button (style/slot-attrs slots :cancel-btn nil
                              {:type "button"
                               :on-click #(run-cancel! st-atom trigger-ref
                                                       props)})
    (or cancel-label "Cancel")]])

(defn- render-edit-mode
  [slots {:inline-edit/keys [id errors] :as st} st-atom trigger-ref props]
  (let [err (first errors)]
    [:<>
     [:div (style/slot-attrs slots :form)
      [:input (merge (style/slot-attrs slots :input)
                     (ie/build-input-attrs st props)
                     {:on-change #(swap! st-atom ie/set-draft
                                         (.. % -target -value))
                      :on-key-down #(edit-key-handler st-atom trigger-ref
                                                      props %)})]
      [render-edit-actions slots st-atom trigger-ref props]]
     (when err
       [:div (style/slot-attrs slots :error nil
                               {:id (ie/error-id id) :role "alert"})
        (let [{:error/keys [message]} err] (str message))])]))

(defn- render-view-mode
  [slots {:inline-edit/keys [value] :as st} st-atom trigger-ref
   {:inline-edit/keys [placeholder] :as props}]
  (let [disp (ti/format-value value props)
        shown (if (= "" disp) (or placeholder "Click to edit") disp)]
    [:button (merge (style/slot-attrs slots :trigger)
                    (ie/build-trigger-attrs st props)
                    {:ref #(reset! trigger-ref %)
                     :on-click #(swap! st-atom ie/start-edit props)})
     shown]))

(defn inline-edit
  "Renders view/edit inline field with validation and trigger focus restore."
  [{:inline-edit/keys [value] :as props}]
  (r/with-let [st-atom (r/atom (ie/init-state props))
               trigger-ref (atom nil)]
    (when (contains? props :inline-edit/value)
      (let [cur @st-atom
            nxt (ie/reconcile-external cur value props)]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (let [{:inline-edit/keys [editing?] :as st} @st-atom
          slots (style/resolve-slots props :inline-edit st)
          s-attr {:data-state (ie/data-state st props)}]
      [:div (style/slot-attrs slots :root s-attr)
       (if editing?
         [render-edit-mode slots st st-atom trigger-ref props]
         [render-view-mode slots st st-atom trigger-ref props])])))
