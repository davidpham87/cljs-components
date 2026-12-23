(ns cljs-components.ui.menu
  "Thin Reagent dropdown menu adapter composing headless.menu and roving."
  (:require [cljs-components.headless.menu :as menu]
            [cljs-components.rf.menu :as rf-menu]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- focus-item!
  [menu-id item-id]
  (when (and item-id (exists? js/document))
    (when-let [el (.getElementById js/document
                                   (menu/item-dom-id menu-id item-id))]
      (when (fn? (.-focus el)) (.focus el)))))

(defn- focus-trigger!
  [trigger-ref]
  (when-let [el @trigger-ref]
    (when (fn? (.-focus el)) (.focus el))))

(defn- attach-outside!
  [root-ref on-close]
  (when (exists? js/document)
    (let [handler (fn [^js e]
                    (let [root @root-ref
                          tgt (.-target e)]
                      (when (and root tgt (not (.contains root tgt)))
                        (on-close))))]
      (.addEventListener js/document "pointerdown" handler)
      handler)))

(defn- detach-outside!
  [handler]
  (when (and handler (exists? js/document))
    (.removeEventListener js/document "pointerdown" handler)))

(defn- render-menu-item
  [slots st item on-select on-activate]
  (if (menu/separator? item)
    ^{:key (str "sep-" (:item/id item))}
    [:div (style/slot-attrs slots :separator nil
                            (menu/build-item-attrs st item))]
    (let [iid (:item/id item)
          dis? (boolean (:item/disabled? item))
          attrs (merge (style/slot-attrs slots :item nil
                                         (menu/build-item-attrs st item))
                       {:on-mouse-enter #(when-not dis? (on-activate iid))
                        :on-click #(when-not dis? (on-select item))})]
      ^{:key (str iid)}
      [:div attrs
       [:span (style/slot-attrs slots :label) (:item/label item)]
       (when-let [sc (:item/shortcut item)]
         [:span (style/slot-attrs slots :shortcut) sc])])))

(defn- render-menu-dom
  [st items handlers props root-ref trigger-ref]
  (let [open? (boolean (:menu/open? st))
        slots (style/resolve-slots props :dropdown-menu st)
        ds {:data-state (if open? "open" "closed")}
        on-sel (fn [item] ((:on-select handlers) item trigger-ref))]
    [:div (merge (style/slot-attrs slots :root ds)
                 {:ref #(reset! root-ref %)})
     [:button (merge (style/slot-attrs slots :trigger nil
                                       (menu/build-trigger-attrs st props))
                     {:ref #(reset! trigger-ref %)
                      :on-click (:on-toggle handlers)
                      :on-key-down (:on-trigger-key handlers)})
      (or (:menu/trigger props) "Menu")]
     [:div (merge (style/slot-attrs slots :menu nil
                                    (menu/build-menu-attrs st props))
                  {:on-key-down #((:on-menu-key handlers) % trigger-ref)})
      (map #(render-menu-item slots st % on-sel (:on-activate handlers))
           items)]]))

(defn- render-menu-view
  [st items handlers props]
  (r/with-let [root-ref (atom nil)
               trigger-ref (atom nil)
               outside-fn (atom nil)]
    (detach-outside! @outside-fn)
    (reset! outside-fn (when (:menu/open? st)
                         (attach-outside! root-ref (:on-close handlers))))
    (render-menu-dom st items handlers props root-ref trigger-ref)
    (finally (detach-outside! @outside-fn))))

(defn- notify-select
  [props item]
  (when-let [f (:on-select props)]
    (f (:item/id item) item)))

(defn- modifier-chord?
  [^js e]
  (boolean (or (.-ctrlKey e) (.-metaKey e) (.-altKey e))))

(defn- clear-focus-timer!
  [t-atom]
  (when-let [h @t-atom]
    (js/clearTimeout h)
    (reset! t-atom nil)))

(defn- schedule-focus!
  [t-atom menu-id item-id]
  (clear-focus-timer! t-atom)
  (when item-id
    (reset! t-atom
            (js/setTimeout
             #(do (reset! t-atom nil)
                  (focus-item! menu-id item-id))
             0))))

(defn- rf-toggle!
  [rf-id st items props t-atom]
  (let [was-open? (boolean (:menu/open? st))]
    (rf/dispatch-sync [::rf-menu/toggle rf-id items props])
    (when-not was-open?
      (schedule-focus! t-atom (:menu/id st)
                       (first (menu/enabled-ids items))))))

(defn- rf-trigger-key!
  [rf-id st items props t-atom ^js e]
  (when-not (modifier-chord? e)
    (let [res (menu/on-trigger-key-down st items (.-key e))
          pos (if (= "ArrowUp" (.-key e)) :last :first)]
      (when (:prevent-default? res) (.preventDefault e))
      (when-let [fid (:focus-id res)]
        (rf/dispatch-sync [::rf-menu/open rf-id items pos props])
        (schedule-focus! t-atom (:menu/id st) fid)))))

(defn- rf-menu-key!
  [rf-id st items props ^js e trigger-ref]
  (when-not (and (modifier-chord? e) (= 1 (count (.-key e))))
    (let [now (js/Date.now)
          res (menu/on-menu-key-down st items (.-key e) now)]
      (when (:prevent-default? res) (.preventDefault e))
      (rf/dispatch-sync [::rf-menu/key-down rf-id items (.-key e) now props])
      (when (and (= :select (:action res)) (:item res))
        (notify-select props (:item res)))
      (when-let [fid (:focus-id res)] (focus-item! (:menu/id st) fid))
      (when (:restore-focus? res) (focus-trigger! trigger-ref)))))

(defn- rf-handlers
  [rf-id st items props t-atom]
  {:on-toggle #(rf-toggle! rf-id st items props t-atom)
   :on-close #(rf/dispatch-sync [::rf-menu/close rf-id props])
   :on-activate #(rf/dispatch-sync [::rf-menu/activate rf-id items % props])
   :on-select (fn [item trigger-ref]
                (rf/dispatch-sync [::rf-menu/select rf-id item props])
                (notify-select props item)
                (focus-trigger! trigger-ref))
   :on-trigger-key #(rf-trigger-key! rf-id st items props t-atom %)
   :on-menu-key #(rf-menu-key! rf-id st items props %1 %2)})

(defn- local-toggle!
  [st-atom items props t-atom]
  (let [nxt (swap! st-atom menu/toggle-menu items)]
    (when-let [f (:on-open-change props)] (f (:menu/open? nxt)))
    (when (:menu/open? nxt)
      (schedule-focus! t-atom (:menu/id nxt) (:menu/active-id nxt)))))

(defn- local-trigger-key!
  [st-atom items t-atom ^js e]
  (when-not (modifier-chord? e)
    (let [res (menu/on-trigger-key-down @st-atom items (.-key e))]
      (when (:prevent-default? res) (.preventDefault e))
      (reset! st-atom (:state res))
      (when-let [fid (:focus-id res)]
        (schedule-focus! t-atom (:menu/id @st-atom) fid)))))

(defn- local-menu-key!
  [st-atom items props ^js e trigger-ref]
  (when-not (and (modifier-chord? e) (= 1 (count (.-key e))))
    (let [res (menu/on-menu-key-down @st-atom items (.-key e) (js/Date.now))]
      (when (:prevent-default? res) (.preventDefault e))
      (reset! st-atom (:state res))
      (when (and (= :select (:action res)) (:item res))
        (notify-select props (:item res)))
      (when-let [fid (:focus-id res)] (focus-item! (:menu/id @st-atom) fid))
      (when (:restore-focus? res) (focus-trigger! trigger-ref)))))

(defn- local-handlers
  [st-atom items props t-atom]
  {:on-toggle (fn [] (local-toggle! st-atom items props t-atom))
   :on-close (fn []
               (swap! st-atom menu/close-menu)
               (when-let [f (:on-open-change props)] (f false)))
   :on-activate #(swap! st-atom menu/activate-item items %)
   :on-select (fn [item trigger-ref]
                (swap! st-atom menu/close-menu)
                (notify-select props item)
                (focus-trigger! trigger-ref))
   :on-trigger-key #(local-trigger-key! st-atom items t-atom %)
   :on-menu-key #(local-menu-key! st-atom items props %1 %2)})

(defn- menu-reframe
  [rf-id items props]
  (r/with-let [_ (rf/dispatch-sync [::rf-menu/init rf-id props])
               t-atom (atom nil)]
    (when (contains? props :menu/open?)
      (rf/dispatch-sync
       [::rf-menu/reconcile rf-id items (:menu/open? props) props]))
    (let [st (or @(rf/subscribe [::rf-menu/state rf-id])
                 (menu/init-state props))
          h (rf-handlers rf-id st items props t-atom)]
      (render-menu-view st items h props))
    (finally (clear-focus-timer! t-atom)
             (rf/dispatch [::rf-menu/dispose rf-id]))))

(defn- menu-local
  [items props]
  (r/with-let [st-atom (r/atom (menu/init-state props))
               t-atom (atom nil)]
    (when (contains? props :menu/open?)
      (let [cur @st-atom
            nxt (menu/reconcile-external cur items (:menu/open? props))]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (render-menu-view @st-atom items
                      (local-handlers st-atom items props t-atom)
                      props)
    (finally (clear-focus-timer! t-atom))))

(defn dropdown-menu
  "Renders an accessible dropdown menu in Controlled or Re-frame mode."
  [props]
  (let [items (vec (or (:menu/items props) []))]
    (if-let [rf-id (:rf/id props)]
      [menu-reframe rf-id items props]
      [menu-local items props])))
