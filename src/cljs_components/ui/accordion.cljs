(ns cljs-components.ui.accordion
  "Thin Reagent adapter for WAI-ARIA accordion composing headless.roving."
  (:require [cljs-components.headless.accordion :as acc]
            [cljs-components.rf.accordion :as rf-acc]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- heading-tag
  [level]
  (case (long (or level 3))
    1 :h1 2 :h2 3 :h3 4 :h4 5 :h5 6 :h6 :h3))

(defn- focus-trigger!
  [acc-id item-id]
  (when (and (some? item-id) (exists? js/document))
    (when-let [^js el (.getElementById js/document
                                       (acc/trigger-dom-id acc-id item-id))]
      (.focus el))))

(defn- render-item
  [slots st item on-toggle on-key props]
  (let [iid (:item/id item)
        s-attr {:data-state (if (acc/expanded? st iid) "open" "closed")}
        h-tag (heading-tag (:accordion/heading-level props))
        btn-a (merge (style/slot-attrs slots :trigger s-attr)
                     (acc/build-trigger-attrs st item)
                     {:on-click #(on-toggle iid) :on-key-down on-key})]
    ^{:key (str iid)}
    [:div (style/slot-attrs slots :item s-attr)
     [h-tag (style/slot-attrs slots :heading s-attr)
      [:button btn-a
       (:item/title item)
       [:span (style/slot-attrs slots :indicator s-attr
                                {:aria-hidden "true"})]]]
     [:div (merge (style/slot-attrs slots :panel s-attr)
                  (acc/build-panel-attrs st item))
      [:div (style/slot-attrs slots :panel-body s-attr)
       (:item/content item)]]]))

(defn- render-body
  [st items on-toggle on-key props]
  (let [slots (style/resolve-slots props :accordion st)]
    [:div (style/slot-attrs slots :root nil
                            {:data-state (if (seq (:accordion/expanded st))
                                           "open" "closed")})
     (doall
      (map #(render-item slots st % on-toggle on-key props) items))]))

(defn- acc-rf-key!
  [rf-id st items props ^js e]
  (let [k (.-key e)]
    (when (#{"ArrowDown" "ArrowUp" "Home" "End"} k)
      (let [res (acc/on-key-down st items k)]
        (when (:prevent-default? res)
          (.preventDefault e)
          (rf/dispatch-sync [::rf-acc/key-down rf-id k items props])
          (focus-trigger! (:accordion/id st) (:focus-id res)))))))

(defn- accordion-reframe
  [rf-id items props]
  (r/with-let [_ (rf/dispatch-sync [::rf-acc/init rf-id props])]
    (when (contains? props :accordion/expanded)
      (rf/dispatch-sync [::rf-acc/reconcile rf-id
                         (:accordion/expanded props) props]))
    (let [st (or @(rf/subscribe [::rf-acc/state rf-id])
                 (acc/init-state props))
          on-tog #(rf/dispatch-sync [::rf-acc/toggle rf-id % items props])
          on-key #(acc-rf-key! rf-id st items props %)]
      (render-body st items on-tog on-key props))
    (finally (rf/dispatch [::rf-acc/dispose rf-id]))))

(defn- acc-local-key!
  [st-atom items ^js e]
  (let [k (.-key e)]
    (when (#{"ArrowDown" "ArrowUp" "Home" "End"} k)
      (let [res (acc/on-key-down @st-atom items k)]
        (when (:prevent-default? res)
          (.preventDefault e)
          (reset! st-atom (:state res))
          (focus-trigger! (:accordion/id @st-atom) (:focus-id res)))))))

(defn- accordion-local
  [items props]
  (r/with-let [st-atom (r/atom (acc/init-state props))]
    (when (contains? props :accordion/expanded)
      (let [cur @st-atom
            nxt (acc/reconcile-external cur (:accordion/expanded props))]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (let [on-tog (fn [iid]
                   (let [nxt (swap! st-atom acc/toggle-item items iid)]
                     (when-let [f (:on-change props)]
                       (f (:accordion/expanded nxt)))))
          on-key #(acc-local-key! st-atom items %)]
      (render-body @st-atom items on-tog on-key props))))

(defn accordion
  "Renders an accessible accordion (Controlled or Re-frame via :rf/id)."
  [props]
  (let [items (vec (or (:accordion/items props) []))]
    (if-let [rf-id (:rf/id props)]
      [accordion-reframe rf-id items props]
      [accordion-local items props])))
