(ns cljs-components.headless.context-menu
  "Pure .cljc context menu reusing headless.menu with viewport clamping."
  (:require [cljs-components.headless.menu :as menu]
            [malli.core :as m]))

(def ContextMenuState
  "Open Malli schema extending MenuState with viewport coordinates."
  [:map {:closed false}
   [:menu/id :string]
   [:menu/open? :boolean]
   [:menu/active-id :any]
   [:context-menu/x number?]
   [:context-menu/y number?]])

(defn clamp-position
  "Clamps (x, y) coordinates so menu rectangle stays inside viewport bounds."
  [x y {:keys [viewport-w viewport-h menu-w menu-h padding]
        :or {viewport-w 1024 viewport-h 768 menu-w 200 menu-h 240 padding 8}}]
  (let [pad (max 0 padding)
        max-x (max pad (- viewport-w menu-w pad))
        max-y (max pad (- viewport-h menu-h pad))]
    {:x (max pad (min max-x x))
     :y (max pad (min max-y y))}))

(defn separator?
  "Delegates separator detection to headless.menu."
  [item]
  (menu/separator? item))

(defn init-state
  "Constructs initial context menu state from open-map props."
  [{ctx-id :context-menu/id menu-id :menu/id :as props}]
  (let [id (or ctx-id menu-id "cc-context-menu")]
    (merge (menu/init-state (assoc props :menu/id id))
           {:context-menu/x 0
            :context-menu/y 0})))

(defn open-at
  "Opens context menu at clamped viewport coordinates (x, y)."
  ([state items x y]
   (open-at state items x y {}))
  ([state items x y bounds]
   (let [{cx :x cy :y} (clamp-position x y bounds)]
     (-> (menu/open-menu state items :first)
         (assoc :context-menu/x cx :context-menu/y cy)))))

(defn close-menu
  "Closes context menu and clears active item/typeahead."
  [state]
  (menu/close-menu state))

(defn activate-item
  "Activates item-id if selectable."
  [state items item-id]
  (menu/activate-item state items item-id))

(defn open-key?
  "True for Shift+F10 or ContextMenu keyboard triggers."
  [key-evt]
  (let [k (:key key-evt)]
    (or (= "ContextMenu" k)
        (and (= "F10" k) (boolean (:shift? key-evt))))))

(defn on-target-key-down
  "Opens context menu on Shift+F10 / ContextMenu key."
  [state items key-evt bounds]
  (if (open-key? key-evt)
    (let [x (or (:x bounds) 16)
          y (or (:y bounds) 16)
          {:menu/keys [active-id] :as s1} (open-at state items x y bounds)]
      {:state s1 :focus-id active-id :prevent-default? true})
    {:state state :prevent-default? false}))

(defn on-menu-key-down
  "Delegates keyboard nav, typeahead, Enter/Space, and Escape to menu."
  ([state items key-name]
   (menu/on-menu-key-down state items key-name 0))
  ([state items key-name now-ms]
   (menu/on-menu-key-down state items key-name now-ms)))

(defn build-menu-attrs
  "Builds WAI-ARIA role=menu container attributes."
  [state props]
  (menu/build-menu-attrs state props))

(defn build-item-attrs
  "Builds WAI-ARIA menuitem or separator attributes."
  [state item]
  (menu/build-item-attrs state item))

(defn valid-state?
  "Validates a state map against ContextMenuState."
  [state]
  (m/validate ContextMenuState state))
