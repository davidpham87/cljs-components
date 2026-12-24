(ns cljs-components.headless.menu
  "Pure .cljc dropdown menu state machine composing headless.roving."
  (:require [cljs-components.headless.roving :as roving]
            [clojure.string :as str]
            [malli.core :as m]))

(def MenuItem
  "Open Malli schema for a dropdown menu item or separator."
  [:map {:closed false}
   [:item/id :any]
   [:item/label {:optional true} :string]
   [:item/kind {:optional true} [:enum :item :separator]]
   [:item/disabled? {:optional true} :boolean]
   [:item/shortcut {:optional true} :string]])

(def MenuState
  "Open Malli schema for isolated dropdown menu state."
  [:map {:closed false}
   [:menu/id :string]
   [:menu/open? :boolean]
   [:menu/active-id :any]
   [:menu/typeahead :string]
   [:menu/typeahead-ts :int]
   [:menu/last-external :any]])

(defn separator?
  "Returns true when item represents a visual separator."
  [{:item/keys [kind separator?]}]
  (or (= :separator kind)
      (boolean separator?)))

(defn- non-selectable?
  [{:item/keys [disabled?] :as item}]
  (or (separator? item) (boolean disabled?)))

(def ^:private roving-opts
  {:id-key :item/id
   :disabled-fn non-selectable?
   :orientation :vertical
   :wrap? true})

(defn- key-str
  [item-id]
  (if (keyword? item-id)
    (if-let [ns-part (namespace item-id)]
      (str ns-part "-" (name item-id))
      (name item-id))
    (str item-id)))

(defn trigger-id
  "Deterministic DOM id for the menu trigger button."
  [menu-id]
  (str menu-id "-trigger"))

(defn list-id
  "Deterministic DOM id for the menu container."
  [menu-id]
  (str menu-id "-menu"))

(defn item-dom-id
  "Deterministic DOM id for an individual menu item."
  [menu-id item-id]
  (str menu-id "-item-" (key-str item-id)))

(defn enabled-items
  "Returns vector of selectable (non-separator, non-disabled) items."
  [items]
  (vec (remove non-selectable? (or items []))))

(defn enabled-ids
  "Returns vector of selectable item IDs in declaration order."
  [items]
  (roving/enabled-ids items roving-opts))

(defn- find-item
  [items item-id]
  (some (fn [{:item/keys [id] :as item}] (when (= id item-id) item))
        (or items [])))

(defn- rotated-from
  [coll current-id]
  (let [n (count coll)
        idx (first (keep-indexed
                    (fn [i {:item/keys [id]}] (when (= id current-id) i))
                    coll))]
    (if (and idx (pos? n))
      (let [start (mod (inc idx) n)]
        (concat (subvec coll start) (subvec coll 0 start)))
      coll)))

(defn typeahead-match
  "Finds the next enabled item whose label starts with prefix."
  [items prefix current-id]
  (when-not (str/blank? prefix)
    (let [needle (str/lower-case prefix)
          cands (enabled-items items)
          ordered (if (= 1 (count needle))
                    (rotated-from cands current-id)
                    (concat (when-let [cur (find-item cands current-id)] [cur])
                            (rotated-from cands current-id)))]
      (some (fn [{:item/keys [id label]}]
              (when (str/starts-with? (str/lower-case (str label)) needle)
                id))
            ordered))))

(defn init-state
  "Constructs initial dropdown menu state from open-map props."
  [{:menu/keys [id open? default-open?]}]
  {:menu/id (or id "cc-menu")
   :menu/open? (boolean (or open? default-open?))
   :menu/active-id nil
   :menu/typeahead ""
   :menu/typeahead-ts 0
   :menu/last-external open?})

(defn open-menu
  "Opens menu and activates :first or :last enabled item."
  ([state items]
   (open-menu state items :first))
  ([state items pos]
   (let [target (if (= :last pos)
                  (roving/last-enabled-id items roving-opts)
                  (roving/first-enabled-id items roving-opts))]
     (assoc state
            :menu/open? true
            :menu/active-id target
            :menu/typeahead ""
            :menu/typeahead-ts 0))))

(defn close-menu
  "Closes menu and clears active item and typeahead buffer."
  [state]
  (assoc state
         :menu/open? false
         :menu/active-id nil
         :menu/typeahead ""
         :menu/typeahead-ts 0))

(defn toggle-menu
  "Toggles menu open/closed state."
  [{:menu/keys [open?] :as state} items]
  (if open?
    (close-menu state)
    (open-menu state items :first)))

(defn reconcile-external
  "Syncs controlled external :menu/open? when it changes."
  [{:menu/keys [last-external] :as state} items ext-open?]
  (if (= ext-open? last-external)
    state
    (let [s1 (assoc state :menu/last-external ext-open?)]
      (if ext-open? (open-menu s1 items :first) (close-menu s1)))))

(defn activate-item
  "Activates item-id if it is enabled."
  [state items item-id]
  (if (some #{item-id} (enabled-ids items))
    (assoc state :menu/active-id item-id)
    state))

(defn typeahead
  "Applies a printable character to the typeahead buffer and moves focus."
  ([state items ch now-ms]
   (typeahead state items ch now-ms 500))
  ([{:menu/keys [typeahead-ts active-id] ta-buf :menu/typeahead :as state}
    items ch now-ms timeout-ms]
   (let [expired? (> (- now-ms (or typeahead-ts 0)) timeout-ms)
         base (if expired? "" (or ta-buf ""))
         buf (str base ch)
         hit (or (typeahead-match items buf active-id)
                 (typeahead-match items ch active-id))]
     {:state (cond-> (assoc state
                            :menu/typeahead (if (and (= buf ch) (nil? hit))
                                              ""
                                              buf)
                            :menu/typeahead-ts (long now-ms))
               (some? hit) (assoc :menu/active-id hit))
      :focus-id hit
      :prevent-default? true})))

(defn- printable-char?
  [k]
  (and (string? k) (= 1 (count k)) (not= " " k)))

(defn on-trigger-key-down
  "Handles keyboard activation on the menu trigger button."
  [{:menu/keys [open?] :as state} items key-name]
  (cond
    (#{"ArrowDown" "Enter" " "} key-name)
    (let [{:menu/keys [active-id] :as s1} (open-menu state items :first)]
      {:state s1 :focus-id active-id :prevent-default? true})
    (= "ArrowUp" key-name)
    (let [{:menu/keys [active-id] :as s1} (open-menu state items :last)]
      {:state s1 :focus-id active-id :prevent-default? true})
    (and (= "Escape" key-name) open?)
    {:state (close-menu state) :restore-focus? true :prevent-default? true}
    :else
    {:state state :prevent-default? false}))

(defn- select-active
  [{:menu/keys [active-id] :as state} items]
  (let [item (find-item (enabled-items items) active-id)]
    (if item
      {:state (close-menu state) :action :select :item item
       :restore-focus? true :prevent-default? true}
      {:state state :action :none :prevent-default? true})))

(defn on-menu-key-down
  "Handles keyboard navigation, activation, Escape, and typeahead in menu."
  ([state items key-name]
   (on-menu-key-down state items key-name 0))
  ([{:menu/keys [active-id] :as state} items key-name now-ms]
   (cond
     (#{"ArrowDown" "ArrowUp" "Home" "End"} key-name)
     (let [nxt (roving/move items active-id key-name roving-opts)]
       {:state (assoc state :menu/active-id nxt) :action :move
        :focus-id nxt :prevent-default? true})
     (#{"Enter" " "} key-name) (select-active state items)
     (= "Escape" key-name)
     {:state (close-menu state) :action :close
      :restore-focus? true :prevent-default? true}
     (= "Tab" key-name)
     {:state (close-menu state) :action :close
      :restore-focus? false :prevent-default? false}
     (printable-char? key-name)
     (assoc (typeahead state items key-name now-ms) :action :typeahead)
     :else {:state state :action :none :prevent-default? false})))

(defn build-trigger-attrs
  "Builds WAI-ARIA menu trigger button attributes."
  [{:menu/keys [id open?]} {:menu/keys [disabled? aria-label]}]
  (let [is-open? (boolean open?)]
    (cond-> {:id (trigger-id id)
             :type "button"
             :aria-haspopup "menu"
             :aria-expanded is-open?
             :aria-controls (list-id id)
             :data-state (if is-open? "open" "closed")}
      disabled? (assoc :disabled true)
      aria-label (assoc :aria-label aria-label))))

(defn build-menu-attrs
  "Builds WAI-ARIA role=menu container attributes."
  [{:menu/keys [id open?]} {:menu/keys [aria-label]}]
  (let [is-open? (boolean open?)]
    (cond-> {:id (list-id id)
             :role "menu"
             :tab-index -1
             :data-state (if is-open? "open" "closed")}
      (not is-open?) (assoc :hidden true)
      aria-label (assoc :aria-label aria-label)
      (not aria-label) (assoc :aria-labelledby (trigger-id id)))))

(defn build-item-attrs
  "Builds WAI-ARIA menuitem or separator attributes."
  [{:menu/keys [id active-id]} {iid :item/id :item/keys [disabled?] :as item}]
  (if (separator? item)
    {:role "separator" :aria-orientation "horizontal"}
    (let [dis? (boolean disabled?)
          active? (and (not dis?) (= iid active-id))]
      (cond-> {:id (item-dom-id id iid)
               :role "menuitem"
               :tab-index (if active? 0 -1)
               :data-state (cond dis? "disabled" active? "active" :else "idle")}
        dis? (assoc :aria-disabled "true")))))

(defn valid-state?
  "Validates a state map against MenuState."
  [state]
  (m/validate MenuState state))
