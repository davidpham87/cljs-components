(ns cljs-components.headless.navigation
  "Pure .cljc navigation state machine and ARIA builders (router-agnostic)."
  (:require [malli.core :as m]))

(def NavState
  "Open Malli schema for isolated navigation / drawer state."
  [:map {:closed false}
   [:nav/id :string]
   [:nav/active-id :any]
   [:nav/drawer-open? :boolean]
   [:nav/expanded {:optional true} [:set :any]]])

(defn drawer-id
  "Deterministic DOM id for a navigation drawer dialog."
  [nav-id]
  (str nav-id "-drawer"))

(defn group-id
  "Deterministic DOM id for a nested child list under an item."
  [nav-id item-id]
  (let [part (if (keyword? item-id) (name item-id) (str item-id))]
    (str nav-id "-group-" part)))

(defn has-children?
  "True when a navigation item declares one or more :nav/children."
  [item]
  (boolean (seq (:nav/children item))))

(defn expanded-ids
  "Returns the current set of expanded parent item IDs."
  [state]
  (set (or (:nav/expanded state) #{})))

(defn init-state
  "Constructs initial navigation state from props."
  [{:nav/keys [id active-id drawer-open? default-expanded expanded]}]
  (let [exp (set (or expanded default-expanded #{}))]
    {:nav/id (or id "cc-nav")
     :nav/active-id active-id
     :nav/drawer-open? (boolean drawer-open?)
     :nav/expanded exp}))

(defn select-item
  "Updates active item id and closes any open navigation drawer."
  [state item-id]
  (assoc state
         :nav/active-id item-id
         :nav/drawer-open? false))

(defn toggle-drawer
  "Flips drawer open state."
  [state]
  (update state :nav/drawer-open? not))

(defn set-drawer-open
  "Sets drawer open state explicitly."
  [state open?]
  (assoc state :nav/drawer-open? (boolean open?)))

(defn toggle-expanded
  "Toggles membership of item-id in :nav/expanded."
  [state item-id]
  (let [cur (expanded-ids state)]
    (assoc state :nav/expanded
           (if (contains? cur item-id)
             (disj cur item-id)
             (conj cur item-id)))))

(defn set-expanded
  "Replaces :nav/expanded with the supplied collection as a set."
  [state ids]
  (assoc state :nav/expanded (set (or ids #{}))))

(defn ancestors-of
  "Returns ancestor IDs leading to target-id in nested :nav/children."
  [items target-id]
  (loop [stack (mapv #(vector % []) (or items []))]
    (when-let [[{:nav/keys [id children]} path] (peek stack)]
      (cond
        (= id target-id) path
        (seq children)
        (recur (into (pop stack)
                     (map #(vector % (conj path id)) (rseq (vec children)))))
        :else (recur (pop stack))))))

(defn flatten-nav-items
  "Flattens visible nav items honoring expanded-set, recording :depth."
  ([items expanded-set]
   (flatten-nav-items items (set (or expanded-set #{})) 0 []))
  ([items expanded-set depth acc]
   (reduce
    (fn [out {:nav/keys [id children] :as item}]
      (let [branch? (boolean (seq children))
            exp? (and branch? (contains? expanded-set id))
            out' (conj out {:item item :depth depth
                            :has-children? branch? :expanded? exp?})]
        (if exp?
          (flatten-nav-items children expanded-set (inc depth) out')
          out')))
    acc
    (or items []))))

(defn build-expand-btn-attrs
  "Builds ARIA attrs for a branch expand/collapse toggle button."
  [nav-id {:nav/keys [id label]} expanded?]
  (let [exp? (boolean expanded?)
        lbl (str (if exp? "Collapse " "Expand ") (or label (str id)))]
    {:type "button"
     :aria-expanded exp?
     :aria-controls (group-id nav-id id)
     :aria-label lbl}))

(defn build-nav-link-attrs
  "Builds anchor or button nav attributes using aria-current=page."
  [{:nav/keys [id href disabled?]} active-id]
  (let [active? (= id active-id)
        dis? (boolean disabled?)]
    (if href
      (cond-> {:data-state (if active? "active" "inactive")}
        (not dis?) (assoc :href href)
        dis? (assoc :role "link" :aria-disabled "true" :tab-index -1)
        active? (assoc :aria-current "page"))
      (cond-> {:type "button"
               :disabled dis?
               :data-state (if active? "active" "inactive")}
        active? (assoc :aria-current "page")))))

(defn build-menu-trigger-attrs
  "Builds ARIA attributes for a button that opens/toggles a nav drawer."
  [{:nav/keys [id drawer-open?]} {:nav/keys [menu-label]}]
  (let [lbl (or menu-label "Navigation")]
    {:type "button"
     :aria-expanded (boolean drawer-open?)
     :aria-controls (drawer-id id)
     :aria-label lbl
     :title lbl}))

(defn valid-state?
  "Validates a state map against NavState."
  [state]
  (m/validate NavState state))
