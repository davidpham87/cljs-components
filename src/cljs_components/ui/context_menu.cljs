(ns cljs-components.ui.context-menu
  "Thin Reagent context menu adapter (right-click & Shift+F10)."
  (:require [cljs-components.headless.context-menu :as cm]
            [cljs-components.headless.menu :as menu]
            [cljs-components.rf.context-menu :as rf-cm]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- modifier-chord?
  [^js e]
  (boolean (or (.-ctrlKey e) (.-metaKey e) (.-altKey e))))

(defn- viewport-bounds
  []
  {:viewport-w (if (exists? js/window) (.-innerWidth js/window) 1024)
   :viewport-h (if (exists? js/window) (.-innerHeight js/window) 768)
   :menu-w 200 :menu-h 240 :padding 8})

(defn- focus-item!
  [menu-id item-id]
  (when (and item-id (exists? js/document))
    (when-let [el (.getElementById js/document
                                   (menu/item-dom-id menu-id item-id))]
      (when (fn? (.-focus el)) (.focus el)))))

(defn- focus-target!
  [target-ref]
  (when-let [el @target-ref]
    (when (fn? (.-focus el)) (.focus el))))

(defn- attach-outside!
  [root-ref on-close]
  (when (exists? js/document)
    (let [h (fn [^js e]
              (let [root @root-ref
                    tgt (.-target e)]
                (when (and root tgt (not (.contains root tgt)))
                  (on-close))))]
      (.addEventListener js/document "pointerdown" h)
      h)))

(defn- detach-outside!
  [h]
  (when (and h (exists? js/document))
    (.removeEventListener js/document "pointerdown" h)))

(defn- render-item
  [slots st {:item/keys [id disabled? label shortcut] :as item}
   on-select on-activate]
  (if (cm/separator? item)
    ^{:key (str "sep-" id)}
    [:div (style/slot-attrs slots :separator nil
                            (cm/build-item-attrs st item))]
    (let [dis? (boolean disabled?)]
      ^{:key (str id)}
      [:div (merge (style/slot-attrs slots :item nil
                                     (cm/build-item-attrs st item))
                   {:on-mouse-enter #(when-not dis? (on-activate id))
                    :on-click #(when-not dis? (on-select item))})
       [:span (style/slot-attrs slots :label) label]
       (when shortcut [:span (style/slot-attrs slots :shortcut) shortcut])])))

(defn- render-menu-popup
  [slots {:context-menu/keys [x y] :as st} items
   {:keys [on-select on-menu-key on-activate]} props target-ref]
  (let [pos-style {:left (str x "px") :top (str y "px")}
        on-sel (fn [it] (on-select it target-ref))
        m-attrs (merge (style/slot-attrs slots :menu nil
                                         (cm/build-menu-attrs st props))
                       {:style pos-style
                        :on-key-down #(on-menu-key % target-ref)})]
    [:div m-attrs
     (map #(render-item slots st % on-sel on-activate) items)]))

(defn- render-view
  [{:menu/keys [open?] :as st} items
   {:keys [on-close on-context-menu on-target-key] :as handlers}
   props children]
  (r/with-let [root-ref (atom nil)
               target-ref (atom nil)
               outside-fn (atom nil)]
    (detach-outside! @outside-fn)
    (reset! outside-fn (when open?
                         (attach-outside! root-ref on-close)))
    (let [slots (style/resolve-slots props :context-menu st)
          ds {:data-state (if open? "open" "closed")}]
      [:div (merge (style/slot-attrs slots :root ds)
                   {:ref #(reset! root-ref %)})
       (into [:div (merge (style/slot-attrs slots :target ds {:tab-index 0})
                          {:ref #(reset! target-ref %)
                           :on-context-menu on-context-menu
                           :on-key-down on-target-key})]
             children)
       (render-menu-popup slots st items handlers props target-ref)])
    (finally (detach-outside! @outside-fn))))

(defn- notify-select
  [{:keys [on-select]} {:item/keys [id] :as item}]
  (when on-select
    (on-select id item)))

(defn- rf-menu-key!
  [rf-id {:menu/keys [id] :as st} items props ^js e target-ref]
  (when-not (and (modifier-chord? e) (= 1 (count (.-key e))))
    (let [now (js/Date.now)
          {:keys [prevent-default? action item focus-id restore-focus?]}
          (cm/on-menu-key-down st items (.-key e) now)]
      (when prevent-default? (.preventDefault e))
      (rf/dispatch-sync [::rf-cm/key-down rf-id items (.-key e) now props])
      (when (and (= :select action) item)
        (notify-select props item))
      (when focus-id (focus-item! id focus-id))
      (when restore-focus? (focus-target! target-ref)))))

(defn- rf-context-open!
  [rf-id {:menu/keys [id] :as st} items props ^js e]
  (.preventDefault e)
  (rf/dispatch-sync [::rf-cm/open-at rf-id items (.-clientX e) (.-clientY e)
                     (viewport-bounds) props])
  (js/setTimeout #(focus-item! id (first (menu/enabled-ids items))) 0))

(defn- rf-target-key!
  [rf-id {:menu/keys [id] :as st} items props ^js e]
  (let [ke {:key (.-key e) :shift? (boolean (.-shiftKey e))}
        {:keys [prevent-default? focus-id]}
        (cm/on-target-key-down st items ke (viewport-bounds))]
    (when prevent-default?
      (.preventDefault e)
      (rf/dispatch-sync [::rf-cm/open-at rf-id items 16 16
                         (viewport-bounds) props])
      (js/setTimeout #(focus-item! id focus-id) 0))))

(defn- rf-handlers
  [rf-id st items props]
  {:on-context-menu #(rf-context-open! rf-id st items props %)
   :on-target-key #(rf-target-key! rf-id st items props %)
   :on-close #(rf/dispatch-sync [::rf-cm/close rf-id props])
   :on-activate #(rf/dispatch-sync [::rf-cm/activate rf-id items % props])
   :on-select (fn [it target-ref]
                (rf/dispatch-sync [::rf-cm/select rf-id it props])
                (notify-select props it)
                (focus-target! target-ref))
   :on-menu-key #(rf-menu-key! rf-id st items props %1 %2)})

(defn- local-menu-key!
  [st-atom items props ^js e target-ref]
  (when-not (and (modifier-chord? e) (= 1 (count (.-key e))))
    (let [{:keys [prevent-default? state action item focus-id restore-focus?]}
          (cm/on-menu-key-down @st-atom items (.-key e) (js/Date.now))]
      (when prevent-default? (.preventDefault e))
      (reset! st-atom state)
      (when (and (= :select action) item)
        (notify-select props item))
      (when focus-id
        (let [{:menu/keys [id]} @st-atom]
          (focus-item! id focus-id)))
      (when restore-focus? (focus-target! target-ref)))))

(defn- local-context-open!
  [st-atom items ^js e]
  (.preventDefault e)
  (let [{:menu/keys [id active-id] :as nxt}
        (swap! st-atom cm/open-at items (.-clientX e) (.-clientY e)
               (viewport-bounds))]
    (js/setTimeout #(focus-item! id active-id) 0)))

(defn- local-target-key!
  [st-atom items ^js e]
  (let [ke {:key (.-key e) :shift? (boolean (.-shiftKey e))}
        {:keys [prevent-default? state focus-id]}
        (cm/on-target-key-down @st-atom items ke (viewport-bounds))]
    (when prevent-default?
      (.preventDefault e)
      (reset! st-atom state)
      (js/setTimeout
       #(let [{:menu/keys [id]} @st-atom]
          (focus-item! id focus-id))
       0))))

(defn- local-handlers
  [st-atom items props]
  {:on-context-menu #(local-context-open! st-atom items %)
   :on-target-key #(local-target-key! st-atom items %)
   :on-close #(swap! st-atom cm/close-menu)
   :on-activate #(swap! st-atom cm/activate-item items %)
   :on-select (fn [it target-ref]
                (swap! st-atom cm/close-menu)
                (notify-select props it)
                (focus-target! target-ref))
   :on-menu-key #(local-menu-key! st-atom items props %1 %2)})

(defn- context-menu-reframe
  [rf-id items props children]
  (r/with-let [_ (rf/dispatch-sync [::rf-cm/init rf-id props])]
    (let [st (or @(rf/subscribe [::rf-cm/state rf-id])
                 (cm/init-state props))]
      (render-view st items (rf-handlers rf-id st items props) props children))
    (finally (rf/dispatch [::rf-cm/dispose rf-id]))))

(defn context-menu
  "Renders an accessible right-click / Shift+F10 context menu."
  [{:menu/keys [items] rf-id :rf/id :as props} & children]
  (let [items-vec (vec (or items []))]
    (if rf-id
      [context-menu-reframe rf-id items-vec props children]
      (r/with-let [st-atom (r/atom (cm/init-state props))]
        (render-view @st-atom items-vec (local-handlers st-atom items-vec props)
                     props children)))))
