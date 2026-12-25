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
  [{:node/keys [id children disabled?] :as node}
   level parent-id idx sz expanded-set]
  (let [kids (vec (or children []))
        branch? (boolean (seq kids))]
    {:node node :node/id id
     :node/disabled? (boolean disabled?)
     :level level :parent-id parent-id
     :has-children? branch?
     :expanded? (and branch? (contains? expanded-set id))
     :pos-in-set (inc idx) :set-size sz}))

(defn- flatten-level
  [nodes expanded-set level parent-id acc]
  (let [sz (count nodes)]
    (reduce-kv
     (fn [out idx node]
       (let [{:keys [expanded?] nid :node/id
              :as row} (make-row node level parent-id idx sz expanded-set)
             out' (conj out row)]
         (if expanded?
           (flatten-level (:node/children node) expanded-set
                          (inc level) nid out')
           out')))
     acc
     (vec (or nodes [])))))

(defn flatten-visible
  "Flattens visible tree rows in DFS order respecting expanded-set."
  [nodes expanded-set]
  (flatten-level (vec (or nodes [])) (set (or expanded-set #{})) 1 nil []))

(defn- find-row
  [rows node-id]
  (some (fn [{:node/keys [id] :as row}] (when (= node-id id) row)) rows))

(defn sibling-branch-ids
  "Returns vector of branch node IDs sharing the same parent as node-id."
  [nodes expanded-set node-id]
  (let [rows (flatten-visible nodes expanded-set)
        {target-pid :parent-id :as target} (find-row rows node-id)]
    (if target
      (->> rows
           (filter (fn [{:keys [parent-id has-children?]}]
                     (and (= target-pid parent-id) has-children?)))
           (mapv :node/id))
      [])))

(defn init-state
  "Constructs initial tree state from open-map props."
  [{:tree/keys [id default-expanded expanded default-selected selected
                nodes active-id multi?]}]
  (let [exp (set (or default-expanded expanded #{}))
        sel (set (or default-selected selected #{}))
        rows (flatten-visible nodes exp)
        first-id (or active-id (roving/first-enabled-id rows roving-opts))]
    {:tree/id (or id "cc-tree")
     :tree/expanded exp
     :tree/selected sel
     :tree/active-id first-id
     :tree/multi? (boolean multi?)}))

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
  [{:tree/keys [expanded] :as state} node-id]
  (if (contains? expanded node-id)
    (collapse-node state node-id)
    (expand-node state node-id)))

(defn expand-siblings
  "Expands all branch siblings sharing node-id's parent level."
  [{:tree/keys [expanded] :as state} nodes node-id]
  (let [sids (sibling-branch-ids nodes expanded node-id)]
    (update state :tree/expanded into sids)))

(defn select-node
  "Selects an enabled node (single or multi toggle)."
  [{:tree/keys [expanded multi? selected] :as state} nodes node-id]
  (let [rows (flatten-visible nodes expanded)
        {:node/keys [disabled?] :as row} (find-row rows node-id)]
    (if (or (nil? row) disabled?)
      state
      (let [sel (if multi?
                  (if (contains? selected node-id)
                    (disj selected node-id)
                    (conj selected node-id))
                  #{node-id})]
        (assoc state :tree/selected sel :tree/active-id node-id)))))

(defn- handle-arrow-right
  [state rows {:keys [has-children? expanded?] nid :node/id :as cur}]
  (cond
    (nil? cur) {:state state :focus-id nil :prevent-default? false}
    (and has-children? (not expanded?))
    {:state (expand-node state nid) :focus-id nid :prevent-default? true}
    (and has-children? expanded?)
    (let [kids (filter (fn [{:keys [parent-id]}] (= nid parent-id)) rows)
          nxt (roving/first-enabled-id (vec kids) roving-opts)]
      {:state (cond-> state nxt (assoc :tree/active-id nxt))
       :focus-id nxt :prevent-default? true})
    :else {:state state :focus-id nil :prevent-default? false}))

(defn- handle-arrow-left
  [state rows {:keys [has-children? expanded? parent-id] nid :node/id :as cur}]
  (cond
    (nil? cur) {:state state :focus-id nil :prevent-default? false}
    (and has-children? expanded?)
    {:state (collapse-node state nid) :focus-id nid :prevent-default? true}
    (some? parent-id)
    (let [prow (find-row rows parent-id)]
      {:state (assoc state :tree/active-id parent-id)
       :focus-id (when prow parent-id) :prevent-default? true})
    :else {:state state :focus-id nil :prevent-default? false}))

(defn on-key-down
  "Pure WAI-ARIA tree keyboard handler."
  [{:tree/keys [expanded active-id] :as state} nodes key-name]
  (let [rows (flatten-visible nodes expanded)
        cur (find-row rows active-id)]
    (cond
      (#{"ArrowDown" "ArrowUp" "Home" "End"} key-name)
      (let [nxt (roving/move rows active-id key-name roving-opts)]
        {:state (cond-> state nxt (assoc :tree/active-id nxt))
         :focus-id nxt :prevent-default? true})
      (= "ArrowRight" key-name) (handle-arrow-right state rows cur)
      (= "ArrowLeft" key-name) (handle-arrow-left state rows cur)
      (#{"Enter" " "} key-name)
      {:state (select-node state nodes active-id) :focus-id active-id
       :prevent-default? true :selected-id active-id}
      (= "*" key-name)
      {:state (expand-siblings state nodes active-id) :focus-id active-id
       :prevent-default? true}
      :else {:state state :focus-id nil :prevent-default? false})))

(defn build-tree-attrs
  "Builds WAI-ARIA role=tree root container attributes."
  [{:tree/keys [multi?]} {:tree/keys [aria-label]}]
  (cond-> {:role "tree"
           :aria-label (or aria-label "Tree view")}
    multi? (assoc :aria-multiselectable "true")))

(defn- item-data-state
  [dis? sel? active?]
  (cond dis? "disabled" sel? "selected" active? "active" :else "idle"))

(defn build-item-attrs
  "Builds WAI-ARIA role=treeitem attributes for a flattened row."
  [{:tree/keys [id selected active-id]}
   {:keys [level pos-in-set set-size has-children? expanded?]
    nid :node/id dis? :node/disabled?}]
  (let [sel? (contains? selected nid)
        active? (= nid active-id)]
    (cond-> {:id (item-dom-id id nid)
             :role "treeitem"
             :aria-level level
             :aria-posinset pos-in-set
             :aria-setsize set-size
             :aria-selected (boolean sel?)
             :tab-index (if (and active? (not dis?)) 0 -1)
             :data-level (str level)
             :data-state (item-data-state dis? sel? active?)}
      has-children? (assoc :aria-expanded (boolean expanded?))
      dis? (assoc :aria-disabled "true"))))

(defn valid-state?
  "Validates a state map against TreeState."
  [state]
  (m/validate TreeState state))
