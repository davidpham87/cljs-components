(ns cljs-components.ui.tree
  "Thin Reagent WAI-ARIA hierarchical tree-view adapter."
  (:require [cljs-components.headless.tree :as tree]
            [cljs-components.rf.tree :as rf-tree]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- focus-node!
  [tree-id node-id]
  (when (and node-id (exists? js/document))
    (when-let [el (.getElementById js/document
                                   (tree/item-dom-id tree-id node-id))]
      (when (fn? (.-focus el)) (.focus el)))))

(defn- make-row
  [{:node/keys [id children disabled?] :as node} level idx set-size expanded]
  (let [kids (vec (or children []))
        branch? (boolean (seq kids))]
    {:node node
     :node/id id
     :node/disabled? (boolean disabled?)
     :level level
     :has-children? branch?
     :expanded? (and branch? (contains? expanded id))
     :pos-in-set (inc idx)
     :set-size set-size}))

(defn- node-toggle
  [slots {:keys [has-children? expanded?] nid :node/id} on-toggle]
  (when has-children?
    [:span (merge (style/slot-attrs slots :toggle nil {:aria-hidden "true"})
                  {:on-click (fn [^js e]
                               (.stopPropagation e)
                               (on-toggle nid))})
     (if expanded? "▾" "▸")]))

(defn- node-attrs
  [slots st {nid :node/id dis? :node/disabled? :as row} on-select]
  (assoc (style/slot-attrs slots :item nil (tree/build-item-attrs st row))
         :on-click (fn [^js e]
                     (.stopPropagation e)
                     (when-not dis? (on-select nid)))))

(defn- render-node
  [slots {:tree/keys [expanded] :as st}
   {:node/keys [id children icon label] :as node} level idx sz
   {:keys [on-select on-toggle] :as handlers}]
  (let [row (make-row node level idx sz expanded)]
    ^{:key (str id)}
    [:li (node-attrs slots st row on-select)
     (node-toggle slots row on-toggle)
     (when icon
       [:span (style/slot-attrs slots :icon nil {:aria-hidden "true"}) icon])
     [:span (style/slot-attrs slots :label) label]
     (when (:expanded? row)
       [:ul (style/slot-attrs slots :group nil {:role "group"})
        (map-indexed #(render-node slots st %2 (inc level) %1
                                   (count children) handlers) children)])]))

(defn- render-tree
  [st nodes props handlers]
  (let [slots (style/resolve-slots props :tree-view st)]
    [:ul (merge (style/slot-attrs slots :root nil
                                  (tree/build-tree-attrs st props))
                {:on-key-down (:on-key-down handlers)})
     (map-indexed #(render-node slots st %2 1 %1 (count nodes) handlers)
                  nodes)]))

(defn- rf-handlers
  [rf-id st nodes props]
  {:on-toggle #(rf/dispatch-sync [::rf-tree/toggle-expand rf-id % props])
   :on-select #(do (rf/dispatch-sync [::rf-tree/select rf-id nodes % props])
                   (when-let [f (:on-select props)] (f %)))
   :on-key-down (fn [^js e]
                  (let [res (tree/on-key-down st nodes (.-key e))]
                    (when (:prevent-default? res)
                      (.preventDefault e)
                      (rf/dispatch-sync
                       [::rf-tree/key-down rf-id nodes (.-key e) props])
                      (when-let [fid (:focus-id res)]
                        (focus-node! (:tree/id st) fid))
                      (when (and (:selected-id res) (fn? (:on-select props)))
                        ((:on-select props) (:selected-id res))))))})

(defn- local-handlers
  [st-atom nodes props]
  {:on-toggle #(swap! st-atom tree/toggle-expand %)
   :on-select #(do (swap! st-atom tree/select-node nodes %)
                   (when-let [f (:on-select props)] (f %)))
   :on-key-down (fn [^js e]
                  (let [cur @st-atom
                        res (tree/on-key-down cur nodes (.-key e))]
                    (when (:prevent-default? res)
                      (.preventDefault e)
                      (reset! st-atom (:state res))
                      (when-let [fid (:focus-id res)]
                        (focus-node! (:tree/id cur) fid))
                      (when (and (:selected-id res) (fn? (:on-select props)))
                        ((:on-select props) (:selected-id res))))))})

(defn- tree-reframe
  [rf-id nodes props]
  (r/with-let [_ (rf/dispatch-sync [::rf-tree/init rf-id props])]
    (let [st (or @(rf/subscribe [::rf-tree/state rf-id])
                 (tree/init-state props))]
      (render-tree st nodes props (rf-handlers rf-id st nodes props)))
    (finally (rf/dispatch [::rf-tree/dispose rf-id]))))

(defn- tree-local
  [nodes props]
  (r/with-let [st-atom (r/atom (tree/init-state props))]
    (render-tree @st-atom nodes props (local-handlers st-atom nodes props))))

(defn tree-view
  "Renders an accessible hierarchical tree view."
  [{:tree/keys [nodes] rf-id :rf/id :as props}]
  (let [nodes-vec (vec (or nodes []))]
    (if rf-id
      [tree-reframe rf-id nodes-vec props]
      [tree-local nodes-vec props])))
