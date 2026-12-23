(ns cljs-components.headless.tree
  "Pure .cljc hierarchical tree view flattening, selection, and ARIA."
  (:require [cljs-components.headless.roving :as roving]
            [malli.core :as m]))

(def TreeNode
  "Open Malli schema for a hierarchical tree node."
  [:map {:closed false}
   [:node/id :any]
   [:node/label :string]
   [:node/children {:optional true} [:vector :any]]
   [:node/disabled? {:optional true} :boolean]
   [:node/icon {:optional true} :any]])

(def TreeState
  "Open Malli schema for isolated tree view state."
  [:map {:closed false}
   [:tree/id :string]
   [:tree/expanded [:set :any]]
   [:tree/selected [:set :any]]
   [:tree/active-id :any]
   [:tree/multi? :boolean]])

(def ^:private roving-opts
  {:id-key :node/id
   :disabled-key :node/disabled?
   :orientation :vertical
   :wrap? false})

(defn item-dom-id
  "Deterministic DOM id for a treeitem node."
  [tree-id node-id]
  (let [s (if (keyword? node-id)
            (str (when-let [n (namespace node-id)] (str n "-"))
                 (name node-id))
            (str node-id))]
    (str tree-id "-node-" s)))

(defn- make-row
  [node level parent-id idx sz expanded-set]
  (let [kids (vec (or (:node/children node) []))
        branch? (boolean (seq kids))]
    {:node node :node/id (:node/id node)
     :node/disabled? (boolean (:node/disabled? node))
     :level level :parent-id parent-id
     :has-children? branch?
     :expanded? (and branch? (contains? expanded-set (:node/id node)))
     :pos-in-set (inc idx) :set-size sz}))

(defn- flatten-level
  [nodes expanded-set level parent-id acc]
  (let [sz (count nodes)]
    (reduce-kv
     (fn [out idx node]
       (let [row (make-row node level parent-id idx sz expanded-set)
             out' (conj out row)]
         (if (:expanded? row)
           (flatten-level (:node/children node) expanded-set
                          (inc level) (:node/id row) out')
           out')))
     acc
     (vec (or nodes [])))))

(defn flatten-visible
  "Flattens visible tree rows in DFS order respecting expanded-set."
  [nodes expanded-set]
  (flatten-level (vec (or nodes [])) (set (or expanded-set #{})) 1 nil []))

(defn- find-row
  [rows node-id]
  (some #(when (= node-id (:node/id %)) %) rows))

(defn sibling-branch-ids
  "Returns vector of branch node IDs sharing the same parent as node-id."
  [nodes expanded-set node-id]
  (let [rows (flatten-visible nodes expanded-set)
        target (find-row rows node-id)
        pid (:parent-id target)]
    (if target
      (->> rows
           (filter #(and (= pid (:parent-id %)) (:has-children? %)))
           (mapv :node/id))
      [])))

(defn init-state
  "Constructs initial tree state from open-map props."
  [props]
  (let [exp (set (or (:tree/default-expanded props) (:tree/expanded props) #{}))
        sel (set (or (:tree/default-selected props) (:tree/selected props) #{}))
        rows (flatten-visible (:tree/nodes props) exp)
        first-id (or (:tree/active-id props)
                     (roving/first-enabled-id rows roving-opts))]
    {:tree/id (or (:tree/id props) "cc-tree")
     :tree/expanded exp
     :tree/selected sel
     :tree/active-id first-id
     :tree/multi? (boolean (:tree/multi? props))}))

(defn expand-node
  "Adds node-id to expanded set."
  [state node-id]
  (update state :tree/expanded conj node-id))

(defn collapse-node
  "Removes node-id from expanded set."
  [state node-id]
  (update state :tree/expanded disj node-id))

(defn toggle-expand
  "Toggles expansion state of branch node-id."
  [state node-id]
  (if (contains? (:tree/expanded state) node-id)
    (collapse-node state node-id)
    (expand-node state node-id)))

(defn expand-siblings
  "Expands all branch siblings sharing node-id's parent level."
  [state nodes node-id]
  (let [sids (sibling-branch-ids nodes (:tree/expanded state) node-id)]
    (update state :tree/expanded into sids)))

(defn select-node
  "Selects an enabled node (single or multi toggle)."
  [state nodes node-id]
  (let [rows (flatten-visible nodes (:tree/expanded state))
        row (find-row rows node-id)]
    (if (or (nil? row) (:node/disabled? row))
      state
      (let [sel (if (:tree/multi? state)
                  (if (contains? (:tree/selected state) node-id)
                    (disj (:tree/selected state) node-id)
                    (conj (:tree/selected state) node-id))
                  #{node-id})]
        (assoc state :tree/selected sel :tree/active-id node-id)))))

(defn- handle-arrow-right
  [state rows cur]
  (cond
    (nil? cur) {:state state :focus-id nil :prevent-default? false}
    (and (:has-children? cur) (not (:expanded? cur)))
    {:state (expand-node state (:node/id cur))
     :focus-id (:node/id cur) :prevent-default? true}
    (and (:has-children? cur) (:expanded? cur))
    (let [kids (filter #(= (:node/id cur) (:parent-id %)) rows)
          nxt (roving/first-enabled-id (vec kids) roving-opts)]
      {:state (cond-> state nxt (assoc :tree/active-id nxt))
       :focus-id nxt :prevent-default? true})
    :else {:state state :focus-id nil :prevent-default? false}))

(defn- handle-arrow-left
  [state rows cur]
  (cond
    (nil? cur) {:state state :focus-id nil :prevent-default? false}
    (and (:has-children? cur) (:expanded? cur))
    {:state (collapse-node state (:node/id cur))
     :focus-id (:node/id cur) :prevent-default? true}
    (some? (:parent-id cur))
    (let [pid (:parent-id cur)
          prow (find-row rows pid)]
      {:state (assoc state :tree/active-id pid)
       :focus-id (when prow pid) :prevent-default? true})
    :else {:state state :focus-id nil :prevent-default? false}))

(defn on-key-down
  "Pure WAI-ARIA tree keyboard handler."
  [state nodes key-name]
  (let [rows (flatten-visible nodes (:tree/expanded state))
        aid (:tree/active-id state)
        cur (find-row rows aid)]
    (cond
      (#{"ArrowDown" "ArrowUp" "Home" "End"} key-name)
      (let [nxt (roving/move rows aid key-name roving-opts)]
        {:state (cond-> state nxt (assoc :tree/active-id nxt))
         :focus-id nxt :prevent-default? true})
      (= "ArrowRight" key-name) (handle-arrow-right state rows cur)
      (= "ArrowLeft" key-name) (handle-arrow-left state rows cur)
      (#{"Enter" " "} key-name)
      {:state (select-node state nodes aid) :focus-id aid
       :prevent-default? true :selected-id aid}
      (= "*" key-name)
      {:state (expand-siblings state nodes aid) :focus-id aid
       :prevent-default? true}
      :else {:state state :focus-id nil :prevent-default? false})))

(defn build-tree-attrs
  "Builds WAI-ARIA role=tree root container attributes."
  [state props]
  (cond-> {:role "tree"
           :aria-label (or (:tree/aria-label props) "Tree view")}
    (:tree/multi? state) (assoc :aria-multiselectable "true")))

(defn- item-data-state
  [dis? sel? active?]
  (cond dis? "disabled" sel? "selected" active? "active" :else "idle"))

(defn build-item-attrs
  "Builds WAI-ARIA role=treeitem attributes for a flattened row."
  [state row]
  (let [nid (:node/id row)
        dis? (:node/disabled? row)
        sel? (contains? (:tree/selected state) nid)
        active? (= nid (:tree/active-id state))]
    (cond-> {:id (item-dom-id (:tree/id state) nid)
             :role "treeitem"
             :aria-level (:level row)
             :aria-posinset (:pos-in-set row)
             :aria-setsize (:set-size row)
             :aria-selected (boolean sel?)
             :tab-index (if (and active? (not dis?)) 0 -1)
             :data-level (str (:level row))
             :data-state (item-data-state dis? sel? active?)}
      (:has-children? row) (assoc :aria-expanded (boolean (:expanded? row)))
      dis? (assoc :aria-disabled "true"))))

(defn valid-state?
  "Validates a state map against TreeState."
  [state]
  (m/validate TreeState state))
