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
  [item]
  (or (= :separator (:item/kind item))
      (boolean (:item/separator? item))))

(defn- non-navigable?
  [item]
  (or (separator? item) (boolean (:item/disabled? item))))

(defn- roving-opts
  [state]
  {:id-key :item/id
   :disabled-fn non-navigable?
   :orientation (:toolbar/orientation state)
   :dir (:toolbar/dir state)
   :wrap? true})

(defn item-dom-id
  "Deterministic DOM id for a toolbar button."
  [toolbar-id item-id]
  (let [s (if (keyword? item-id) (name item-id) (str item-id))]
    (str toolbar-id "-btn-" s)))

(defn init-state
  "Constructs initial toolbar state from open-map props."
  [props]
  (let [orient (if (= :vertical (:toolbar/orientation props))
                 :vertical :horizontal)
        dir (if (= :rtl (:toolbar/dir props)) :rtl :ltr)
        items (vec (or (:toolbar/items props) []))
        ro {:id-key :item/id :disabled-fn non-navigable?
            :orientation orient :dir dir :wrap? true}
        first-id (or (:toolbar/active-id props)
                     (roving/first-enabled-id items ro))]
    {:toolbar/id (or (:toolbar/id props) "cc-toolbar")
     :toolbar/orientation orient
     :toolbar/dir dir
     :toolbar/active-id first-id}))

(defn on-key-down
  "Pure roving keyboard transition for toolbar items."
  [state items key-name]
  (if-let [nxt (roving/move items (:toolbar/active-id state)
                            key-name (roving-opts state))]
    {:state (assoc state :toolbar/active-id nxt)
     :focus-id nxt :prevent-default? true}
    {:state state :focus-id nil :prevent-default? false}))

(defn build-toolbar-attrs
  "Builds WAI-ARIA role=toolbar container attributes."
  [state props]
  (let [orient (name (:toolbar/orientation state))]
    (cond-> {:role "toolbar"
             :aria-orientation orient
             :aria-label (or (:toolbar/aria-label props) "Toolbar")
             :data-orientation orient}
      (= :rtl (:toolbar/dir state)) (assoc :dir "rtl"))))

(defn build-item-attrs
  "Builds toolbar button or separator attributes."
  [state item]
  (if (separator? item)
    {:role "separator"
     :aria-orientation (if (= :vertical (:toolbar/orientation state))
                         "horizontal" "vertical")}
    (let [iid (:item/id item)
          dis? (boolean (:item/disabled? item))
          active? (and (not dis?) (= iid (:toolbar/active-id state)))]
      (cond-> {:id (item-dom-id (:toolbar/id state) iid)
               :type "button"
               :disabled dis?
               :tab-index (if active? 0 -1)
               :data-state (cond dis? "disabled"
                                 (:item/pressed? item) "on"
                                 :else "off")}
        (contains? item :item/pressed?)
        (assoc :aria-pressed (boolean (:item/pressed? item)))
        (:item/aria-label item) (assoc :aria-label (:item/aria-label item))))))

(defn valid-state?
  "Validates a state map against ToolbarState."
  [state]
  (m/validate ToolbarState state))
