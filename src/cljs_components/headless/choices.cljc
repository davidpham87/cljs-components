(ns cljs-components.headless.choices
  "Pure .cljc canonical choice data, recursive helpers, open adapters,
  and uniform state extraction across cljs-components."
  (:require [malli.core :as m]))

(def Choice
  "Open Malli schema for a canonical choice/navigation node."
  [:map {:closed false}
   [:id :any]
   [:label {:optional true} :string]
   [:icon {:optional true} :any]
   [:children {:optional true} [:vector :any]]])

(def Choices
  "Vector of canonical choice/navigation nodes."
  [:vector :any])

(defn id->dom-str
  "Converts a keyword, symbol, string, or number id to a safe DOM id string."
  [id]
  (cond
    (nil? id) nil
    (keyword? id) (if-let [ns-part (namespace id)]
                    (str ns-part "-" (name id))
                    (name id))
    :else (str id)))

(defn- label-for
  [m id]
  (or (:label m)
      (:title m)
      (:nav/label m)
      (:node/label m)
      (:tab/label m)
      (:option/label m)
      (:item/label m)
      (:step/label m)
      (cond
        (keyword? id) (name id)
        (nil? id) ""
        :else (str id))))

(defn- raw-id
  [m]
  (cond
    (contains? m :id) (:id m)
    (contains? m :value) (:value m)
    (contains? m :nav/id) (:nav/id m)
    (contains? m :node/id) (:node/id m)
    (contains? m :tab/id) (:tab/id m)
    (contains? m :item/id) (:item/id m)
    (contains? m :step/id) (:step/id m)
    (contains? m :option/value) (:option/value m)
    :else nil))

(declare normalize-choices)

(defn normalize-choice
  "Normalizes a primitive or map into an open canonical choice map."
  [entry]
  (if (map? entry)
    (let [cid (raw-id entry)
          kids (or (:children entry)
                   (:nav/children entry)
                   (:node/children entry))
          base (assoc entry
                      :id cid
                      :label (str (label-for entry cid)))]
      (cond-> base
        (seq kids) (assoc :children (normalize-choices kids))))
    {:id entry
     :label (if (keyword? entry) (name entry) (str entry))}))

(defn normalize-choices
  "Normalizes a sequence of choice entries into canonical choice maps."
  [choices]
  (mapv normalize-choice (or choices [])))

(defn valid-choice?
  "Validates a normalized choice map against the open Choice schema."
  [choice]
  (m/validate Choice choice))

(defn valid-choices?
  "Validates a collection of choices against the open Choices schema."
  [choices]
  (m/validate Choices choices))

(defn find-choice
  "Recursively finds the first normalized choice matching target-id."
  [choices target-id]
  (loop [stack (vec (rseq (normalize-choices choices)))]
    (when-let [{:keys [id children] :as node} (peek stack)]
      (if (= id target-id)
        node
        (let [rest-stack (pop stack)]
          (recur (if (seq children)
                   (into rest-stack (rseq children))
                   rest-stack)))))))

(defn choice-path
  "Returns vector of ancestor IDs leading to target-id, or nil."
  [choices target-id]
  (loop [stack (mapv #(vector % []) (rseq (normalize-choices choices)))]
    (when-let [[{:keys [id children]} path] (peek stack)]
      (cond
        (= id target-id) path
        (seq children)
        (recur (into (pop stack)
                     (map #(vector % (conj path id)) (rseq children))))
        :else (recur (pop stack))))))

(defn- flatten-step
  [nodes depth parent-lbl expanded acc]
  (reduce
   (fn [out {:keys [id label children] :as node}]
     (let [flat? (nil? expanded)
           kids? (boolean (seq children))
           dive? (and kids? (or flat? (contains? expanded id)))
           entry (cond-> (assoc node :depth depth)
                   parent-lbl (assoc :parent-label parent-lbl))
           out' (conj out entry)]
       (if dive?
         (flatten-step children (inc depth) label expanded out')
         out')))
   acc
   nodes))

(defn flatten-choices
  "Flattens nested choices recording :depth and :parent-label.
  Pass expanded-set to only descend into expanded branches."
  ([choices]
   (flatten-step (normalize-choices choices) 0 nil nil []))
  ([choices expanded-set]
   (flatten-step (normalize-choices choices) 0 nil (set expanded-set) [])))

(defn- flat-display-label
  [{:keys [label parent-label depth]}]
  (if (and parent-label (pos? (or depth 0)))
    (str parent-label " / " label)
    label))

(defmulti adapt-choice
  "Open multimethod converting a canonical choice map into a target
  component's item/option/node map."
  (fn [kind _choice] kind))

(defmethod adapt-choice :default
  [_ choice]
  choice)

(defmethod adapt-choice :navigation
  [_ {:keys [id label icon children disabled? href badge] :as c}]
  (cond-> (assoc c
                 :nav/id (or (:nav/id c) id)
                 :nav/label (or (:nav/label c) label))
    (some? icon) (assoc :nav/icon icon)
    (some? disabled?) (assoc :nav/disabled? (boolean disabled?))
    (some? href) (assoc :nav/href href)
    (some? badge) (assoc :nav/badge badge)
    (seq children) (assoc :nav/children
                          (mapv #(adapt-choice :navigation %) children))))

(defn- adapt-option
  [{:keys [id value disabled? description] :as c}]
  (let [v (if (contains? c :value) value id)
        lbl (or (:option/label c) (flat-display-label c))]
    (cond-> (assoc c
                   :option/value v
                   :option/label lbl
                   :option/disabled? (boolean (or (:option/disabled? c)
                                                  disabled?)))
      (some? description) (assoc :option/description description))))

(defmethod adapt-choice :select [_ c] (adapt-option c))
(defmethod adapt-choice :radio-group [_ c] (adapt-option c))
(defmethod adapt-choice :checkbox-group [_ c] (adapt-option c))
(defmethod adapt-choice :toggle-group [_ c] (adapt-option c))
(defmethod adapt-choice :combobox [_ c] (adapt-option c))

(defmethod adapt-choice :tabs
  [_ {:keys [id label content disabled? on-close] :as c}]
  (cond-> (assoc c
                 :tab/id (or (:tab/id c) id)
                 :tab/label (or (:tab/label c) (flat-display-label c)))
    (some? content) (assoc :tab/content content)
    (some? disabled?) (assoc :tab/disabled? (boolean disabled?))
    (fn? on-close) (assoc :tab/on-close on-close)))

(defmethod adapt-choice :accordion
  [_ {:keys [id label title content disabled?] :as c}]
  (cond-> (assoc c
                 :item/id (or (:item/id c) id)
                 :item/title (or (:item/title c) title
                                 (flat-display-label c)))
    (some? content) (assoc :item/content content)
    (some? disabled?) (assoc :item/disabled? (boolean disabled?))))

(defmethod adapt-choice :breadcrumb
  [_ {:keys [id href on-click] :as c}]
  (cond-> (assoc c
                 :item/id (or (:item/id c) id)
                 :item/label (or (:item/label c) (flat-display-label c)))
    (some? href) (assoc :item/href href)
    (fn? on-click) (assoc :item/on-click on-click)))

(defmethod adapt-choice :tree-view
  [_ {:keys [id label icon children disabled?] :as c}]
  (cond-> (assoc c
                 :node/id (or (:node/id c) id)
                 :node/label (or (:node/label c) label))
    (some? icon) (assoc :node/icon icon)
    (some? disabled?) (assoc :node/disabled? (boolean disabled?))
    (seq children) (assoc :node/children
                          (mapv #(adapt-choice :tree-view %) children))))

(defmethod adapt-choice :stepper
  [_ {:keys [id description disabled? error?] :as c}]
  (cond-> (assoc c
                 :step/id (or (:step/id c) id)
                 :step/label (or (:step/label c) (flat-display-label c)))
    (some? description) (assoc :step/description description)
    (some? disabled?) (assoc :step/disabled? (boolean disabled?))
    (some? error?) (assoc :step/error? (boolean error?))))

(defmethod adapt-choice :menu
  [_ {:keys [id label kind shortcut disabled? separator?] :as c}]
  (cond-> (assoc c
                 :item/id (or (:item/id c) id)
                 :item/label (or (:item/label c) label))
    (some? kind) (assoc :item/kind kind)
    (some? separator?) (assoc :item/separator? (boolean separator?))
    (some? shortcut) (assoc :item/shortcut shortcut)
    (some? disabled?) (assoc :item/disabled? (boolean disabled?))))

(defmethod adapt-choice :command-palette
  [_ {:keys [id label group parent-label keywords shortcut disabled?] :as c}]
  (let [grp (or (:item/group c) group parent-label)]
    (cond-> (assoc c
                   :item/id (or (:item/id c) id)
                   :item/label (or (:item/label c) label))
      grp (assoc :item/group grp)
      (seq keywords) (assoc :item/keywords (vec keywords))
      (some? shortcut) (assoc :item/shortcut shortcut)
      (some? disabled?) (assoc :item/disabled? (boolean disabled?)))))

(defmethod adapt-choice :toolbar
  [_ {:keys [id label kind shortcut disabled? pressed? aria-label] :as c}]
  (cond-> (assoc c
                 :item/id (or (:item/id c) id)
                 :item/label (or (:item/label c) (flat-display-label c)))
    (some? kind) (assoc :item/kind kind)
    (some? shortcut) (assoc :item/shortcut shortcut)
    (some? disabled?) (assoc :item/disabled? (boolean disabled?))
    (contains? c :pressed?) (assoc :item/pressed? (boolean pressed?))
    (some? aria-label) (assoc :item/aria-label aria-label)))

(def ^:private hierarchical-kinds
  #{:navigation :tree-view :menu})

(defn adapt-choices
  "Normalizes and adapts canonical choices for a target component kind.
  Flat widgets automatically flatten nested :children."
  [kind choices]
  (let [nodes (if (contains? hierarchical-kinds kind)
                (normalize-choices choices)
                (flatten-choices choices))]
    (mapv #(adapt-choice kind %) nodes)))

(defmulti extract-value
  "Open multimethod returning the primary user-facing value from a slice."
  (fn [slice-kw _state] slice-kw))

(defmethod extract-value :default [_ st] st)
(defmethod extract-value :navigation [_ st] (:nav/active-id st))
(defmethod extract-value :select [_ st] (:select/value st))
(defmethod extract-value :radio-group [_ st] (:radio-group/value st))
(defmethod extract-value :checkbox-group [_ st] (:checkbox-group/values st))
(defmethod extract-value :toggle-group [_ st] (:toggle-group/value st))
(defmethod extract-value :combobox [_ st] (:combobox/selected-value st))
(defmethod extract-value :tabs [_ st] (:tabs/active-id st))
(defmethod extract-value :accordion [_ st] (:accordion/expanded st))
(defmethod extract-value :tree-view [_ st] (:tree/selected st))
(defmethod extract-value :stepper [_ st] (:stepper/current-idx st))
(defmethod extract-value :dropdown-menu [_ st] (:menu/active-id st))
(defmethod extract-value :context-menu [_ st] (:menu/active-id st))
(defmethod extract-value :command-palette [_ st] (:command/query st))
(defmethod extract-value :text-input [_ st]
  (if (contains? st :input/value) (:input/value st) (:input/draft st)))
(defmethod extract-value :checkbox [_ st] (:checkbox/checked? st))
(defmethod extract-value :switch [_ st] (:switch/checked? st))
(defmethod extract-value :slider [_ st] (:slider/value st))
(defmethod extract-value :tag-input [_ st] (:tag-input/tags st))
(defmethod extract-value :date-picker [_ st] (:date-picker/value st))
(defmethod extract-value :pagination [_ st] (:pagination/page st))
(defmethod extract-value :dialog [_ st] (:dialog/open? st))
(defmethod extract-value :sheet [_ st] (:sheet/open? st))
(defmethod extract-value :popover [_ st] (:popover/open? st))
(defmethod extract-value :card [_ st] (:card/expanded? st))
(defmethod extract-value :controls [_ st] (:controls/params st))
(defmethod extract-value :form-controller [_ st] (:form/values st))
(defmethod extract-value :split-view [_ st] (:split/pct st))

(def slice-for-kind
  "Maps component kind keywords to their Re-frame slice key."
  {:top-bar :navigation
   :nav-drawer :navigation
   :sidebar :navigation
   :nav-tabs :navigation
   :navigation :navigation
   :dropdown-menu :dropdown-menu
   :menu :dropdown-menu
   :context-menu :context-menu
   :text-field :text-input
   :textarea :text-input
   :code-input :text-input})

(defn resolve-slice-key
  "Resolves a component alias keyword to its canonical Re-frame slice key."
  [kind]
  (get slice-for-kind kind kind))

(defn locate-slice
  "Finds [slice-kw state-map] by id across [:cljs-components/state]."
  ([db id]
   (some (fn [[slice-kw instances]]
           (when (and (map? instances) (contains? instances id))
             [slice-kw (get instances id)]))
         (get db :cljs-components/state)))
  ([db kind id]
   (let [slice-kw (resolve-slice-key kind)]
     (when-let [st (get-in db [:cljs-components/state slice-kw id])]
       [slice-kw st]))))

(defn lookup-state
  "Returns the raw isolated state map for id (or [kind id])."
  ([db id] (second (locate-slice db id)))
  ([db kind id] (second (locate-slice db kind id))))

(defn lookup-value
  "Returns the extracted primary value for id (or [kind id])."
  ([db id]
   (when-let [[slice-kw st] (locate-slice db id)]
     (extract-value slice-kw st)))
  ([db kind id]
   (when-let [[slice-kw st] (locate-slice db kind id)]
     (extract-value slice-kw st))))

(defn lookup-expanded
  "Returns the expanded ID set for a navigation, tree, or accordion slice."
  ([db id]
   (let [st (lookup-state db id)]
     (set (or (:nav/expanded st) (:tree/expanded st)
              (:accordion/expanded st) #{}))))
  ([db kind id]
   (let [st (lookup-state db kind id)]
     (set (or (:nav/expanded st) (:tree/expanded st)
              (:accordion/expanded st) #{})))))

(defn lookup-values
  "Returns {id value} map for a collection of ids or [kind id] tuples."
  [db specs]
  (reduce
   (fn [acc spec]
     (if (vector? spec)
       (let [[kind id] spec]
         (assoc acc id (lookup-value db kind id)))
       (assoc acc spec (lookup-value db spec))))
   {}
   (or specs [])))
