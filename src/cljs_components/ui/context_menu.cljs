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
  [slots st item on-select on-activate]
  (if (cm/separator? item)
    ^{:key (str "sep-" (:item/id item))}
    [:div (style/slot-attrs slots :separator nil
                            (cm/build-item-attrs st item))]
    (let [iid (:item/id item)
          dis? (boolean (:item/disabled? item))]
      ^{:key (str iid)}
      [:div (merge (style/slot-attrs slots :item nil
                                     (cm/build-item-attrs st item))
                   {:on-mouse-enter #(when-not dis? (on-activate iid))
                    :on-click #(when-not dis? (on-select item))})
       [:span (style/slot-attrs slots :label) (:item/label item)]
       (when-let [sc (:item/shortcut item)]
         [:span (style/slot-attrs slots :shortcut) sc])])))

(defn- render-menu-popup
  [slots st items handlers props target-ref]
  (let [pos-style {:left (str (:context-menu/x st) "px")
                   :top (str (:context-menu/y st) "px")}
        on-sel (fn [it] ((:on-select handlers) it target-ref))
        m-attrs (merge (style/slot-attrs slots :menu nil
                                         (cm/build-menu-attrs st props))
                       {:style pos-style
                        :on-key-down #((:on-menu-key handlers) % target-ref)})]
    [:div m-attrs
     (map #(render-item slots st % on-sel (:on-activate handlers)) items)]))

(defn- render-view
  [st items handlers props children]
  (r/with-let [root-ref (atom nil)
               target-ref (atom nil)
               outside-fn (atom nil)]
    (detach-outside! @outside-fn)
    (reset! outside-fn (when (:menu/open? st)
                         (attach-outside! root-ref (:on-close handlers))))
    (let [slots (style/resolve-slots props :context-menu st)
          ds {:data-state (if (:menu/open? st) "open" "closed")}]
      [:div (merge (style/slot-attrs slots :root ds)
                   {:ref #(reset! root-ref %)})
       (into [:div (merge (style/slot-attrs slots :target ds {:tab-index 0})
                          {:ref #(reset! target-ref %)
                           :on-context-menu (:on-context-menu handlers)
                           :on-key-down (:on-target-key handlers)})]
             children)
       (render-menu-popup slots st items handlers props target-ref)])
    (finally (detach-outside! @outside-fn))))

(defn- notify-select
  [props item]
  (when-let [f (:on-select props)]
    (f (:item/id item) item)))

(defn- rf-menu-key!
  [rf-id st items props ^js e target-ref]
  (when-not (and (modifier-chord? e) (= 1 (count (.-key e))))
    (let [now (js/Date.now)
          res (cm/on-menu-key-down st items (.-key e) now)]
      (when (:prevent-default? res) (.preventDefault e))
      (rf/dispatch-sync [::rf-cm/key-down rf-id items (.-key e) now props])
      (when (and (= :select (:action res)) (:item res))
        (notify-select props (:item res)))
      (when-let [fid (:focus-id res)] (focus-item! (:menu/id st) fid))
      (when (:restore-focus? res) (focus-target! target-ref)))))

(defn- rf-context-open!
  [rf-id st items props ^js e]
  (.preventDefault e)
  (rf/dispatch-sync [::rf-cm/open-at rf-id items (.-clientX e) (.-clientY e)
                     (viewport-bounds) props])
  (js/setTimeout #(focus-item! (:menu/id st)
                               (first (menu/enabled-ids items))) 0))

(defn- rf-target-key!
  [rf-id st items props ^js e]
  (let [ke {:key (.-key e) :shift? (boolean (.-shiftKey e))}
        res (cm/on-target-key-down st items ke (viewport-bounds))]
    (when (:prevent-default? res)
      (.preventDefault e)
      (rf/dispatch-sync [::rf-cm/open-at rf-id items 16 16
                         (viewport-bounds) props])
      (js/setTimeout #(focus-item! (:menu/id st) (:focus-id res)) 0))))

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
    (let [res (cm/on-menu-key-down @st-atom items (.-key e) (js/Date.now))]
      (when (:prevent-default? res) (.preventDefault e))
      (reset! st-atom (:state res))
      (when (and (= :select (:action res)) (:item res))
        (notify-select props (:item res)))
      (when-let [fid (:focus-id res)] (focus-item! (:menu/id @st-atom) fid))
      (when (:restore-focus? res) (focus-target! target-ref)))))

(defn- local-context-open!
  [st-atom items ^js e]
  (.preventDefault e)
  (let [nxt (swap! st-atom cm/open-at items (.-clientX e) (.-clientY e)
                   (viewport-bounds))]
    (js/setTimeout #(focus-item! (:menu/id nxt) (:menu/active-id nxt)) 0)))

(defn- local-target-key!
  [st-atom items ^js e]
  (let [ke {:key (.-key e) :shift? (boolean (.-shiftKey e))}
        res (cm/on-target-key-down @st-atom items ke (viewport-bounds))]
    (when (:prevent-default? res)
      (.preventDefault e)
      (reset! st-atom (:state res))
      (js/setTimeout #(focus-item! (:menu/id @st-atom) (:focus-id res)) 0))))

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
  [props & children]
  (let [items (vec (or (:menu/items props) []))]
    (if-let [rf-id (:rf/id props)]
      [context-menu-reframe rf-id items props children]
      (r/with-let [st-atom (r/atom (cm/init-state props))]
        (render-view @st-atom items (local-handlers st-atom items props)
                     props children)))))
