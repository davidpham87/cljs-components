(ns cljs-components.headless.toolbar
  "Pure .cljc WAI-ARIA toolbar composing headless.roving."
  (:require [cljs-components.headless.roving :as roving]
            [malli.core :as m]))

(def ToolbarState
  "Open Malli schema for isolated toolbar roving state."
  [:map {:closed false}
   [:toolbar/id :string]
   [:toolbar/orientation [:enum :horizontal :vertical]]
   [:toolbar/dir [:enum :ltr :rtl]]
   [:toolbar/active-id :any]])

(defn separator?
  "True when toolbar entry is a visual separator."
  [{:item/keys [kind separator?]}]
  (or (= :separator kind)
      (boolean separator?)))

(defn- non-navigable?
  [{:item/keys [disabled?] :as item}]
  (or (separator? item) (boolean disabled?)))

(defn- roving-opts
  [{:toolbar/keys [orientation dir]}]
  {:id-key :item/id
   :disabled-fn non-navigable?
   :orientation orientation
   :dir dir
   :wrap? true})

(defn item-dom-id
  "Deterministic DOM id for a toolbar button."
  [toolbar-id item-id]
  (let [s (if (keyword? item-id) (name item-id) (str item-id))]
    (str toolbar-id "-btn-" s)))

(defn init-state
  "Constructs initial toolbar state from open-map props."
  [{:toolbar/keys [id orientation dir items active-id]}]
  (let [orient (if (= :vertical orientation) :vertical :horizontal)
        d (if (= :rtl dir) :rtl :ltr)
        ro {:id-key :item/id :disabled-fn non-navigable?
            :orientation orient :dir d :wrap? true}
        first-id (or active-id
                     (roving/first-enabled-id (vec (or items [])) ro))]
    {:toolbar/id (or id "cc-toolbar")
     :toolbar/orientation orient
     :toolbar/dir d
     :toolbar/active-id first-id}))

(defn on-key-down
  "Pure roving keyboard transition for toolbar items."
  [{:toolbar/keys [active-id] :as state} items key-name]
  (if-let [nxt (roving/move items active-id key-name (roving-opts state))]
    {:state (assoc state :toolbar/active-id nxt)
     :focus-id nxt :prevent-default? true}
    {:state state :focus-id nil :prevent-default? false}))

(defn build-toolbar-attrs
  "Builds WAI-ARIA role=toolbar container attributes."
  [{:toolbar/keys [orientation dir]} {:toolbar/keys [aria-label]}]
  (let [orient (name orientation)]
    (cond-> {:role "toolbar"
             :aria-orientation orient
             :aria-label (or aria-label "Toolbar")
             :data-orientation orient}
      (= :rtl dir) (assoc :dir "rtl"))))

(defn build-item-attrs
  "Builds toolbar button or separator attributes."
  [{:toolbar/keys [id orientation active-id]}
   {iid :item/id :item/keys [disabled? pressed? aria-label] :as item}]
  (if (separator? item)
    {:role "separator"
     :aria-orientation (if (= :vertical orientation) "horizontal" "vertical")}
    (let [dis? (boolean disabled?)
          active? (and (not dis?) (= iid active-id))]
      (cond-> {:id (item-dom-id id iid)
               :type "button"
               :disabled dis?
               :tab-index (if active? 0 -1)
               :data-state (cond dis? "disabled" pressed? "on" :else "off")}
        (contains? item :item/pressed?) (assoc :aria-pressed (boolean pressed?))
        aria-label (assoc :aria-label aria-label)))))

(defn valid-state?
  "Validates a state map against ToolbarState."
  [state]
  (m/validate ToolbarState state))
