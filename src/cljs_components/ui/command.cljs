(ns cljs-components.ui.command
  "Thin Reagent native <dialog> command palette with optional Mod+K hotkey."
  (:require [cljs-components.headless.command :as cmd]
            [cljs-components.headless.dialog :as dlg]
            [cljs-components.rf.command :as rf-cmd]
            [cljs-components.style.core :as style]
            [clojure.string :as str]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- sync-dialog!
  [^js el open? input-ref]
  (when el
    (let [is-open? (boolean (.-open el))]
      (cond
        (and open? (not is-open?) (fn? (.-showModal el)))
        (do (.showModal el)
            (when-let [inp @input-ref]
              (when (fn? (.-focus inp)) (.focus inp))))
        (and (not open?) is-open? (fn? (.-close el)))
        (.close el)))))

(defn- outside-event?
  [^js e ^js el]
  (let [rect (.getBoundingClientRect el)]
    (dlg/point-outside-rect? (.-clientX e) (.-clientY e)
                             {:left (.-left rect) :right (.-right rect)
                              :top (.-top rect) :bottom (.-bottom rect)})))

(defn- attach-hotkey!
  [enabled? on-toggle]
  (when (and enabled? (exists? js/document))
    (let [h (fn [^js e]
              (when (and (or (.-metaKey e) (.-ctrlKey e))
                         (= "k" (str/lower-case (str (.-key e)))))
                (.preventDefault e)
                (on-toggle)))]
      (.addEventListener js/document "keydown" h)
      h)))

(defn- detach-hotkey!
  [handler]
  (when (and handler (exists? js/document))
    (.removeEventListener js/document "keydown" handler)))

(defn- render-item
  [slots st {:item/keys [id disabled? label shortcut] :as item} on-select]
  (let [attrs (merge (style/slot-attrs slots :item nil
                                       (cmd/build-item-attrs st item))
                     {:on-click #(when-not (boolean disabled?)
                                   (on-select item))})]
    ^{:key (str id)}
    [:li attrs
     [:span (style/slot-attrs slots :label) label]
     (when shortcut [:span (style/slot-attrs slots :shortcut) shortcut])]))

(defn- render-groups
  [slots st groups {:command/keys [empty-text]} on-select]
  [:ul (style/slot-attrs slots :list nil (cmd/build-list-attrs st))
   (if (seq groups)
     (for [{:group/keys [label items]} groups]
       ^{:key (str "g-" (or label "default"))}
       [:li (style/slot-attrs slots :group nil {:role "presentation"})
        (when label
          [:div (style/slot-attrs slots :group-label) label])
        [:ul {:role "group"}
         (map #(render-item slots st % on-select) items)]])
     [:li (style/slot-attrs slots :empty nil {:role "presentation"})
      (or empty-text "No matching commands")])])

(defn- light-dismiss-attrs
  [pressed-out]
  {:on-pointer-down
   (fn [^js e]
     (reset! pressed-out (outside-event? e (.-currentTarget e))))
   :on-pointer-up
   (fn [^js e]
     (when (and @pressed-out (outside-event? e (.-currentTarget e)))
       (reset! pressed-out false)
       (when (fn? (.-close (.-currentTarget e)))
         (.close (.-currentTarget e)))))})

(defn- palette-dialog-attrs
  [slots {:command/keys [open?] :as st} props on-close input-ref pressed-out]
  (merge (style/slot-attrs slots :dialog nil (cmd/build-dialog-attrs st props))
         {:ref #(sync-dialog! % open? input-ref) :on-close on-close}
         (light-dismiss-attrs pressed-out)))

(defn- render-palette-dom
  [{:command/keys [query recent-ids] :as st} items
   {:keys [on-close on-query on-key-down on-select]} props
   input-ref pressed-out]
  (let [slots (style/resolve-slots props :command-palette st :dialog)
        groups (cmd/group-items (cmd/filter-items items query recent-ids))
        d-attrs (palette-dialog-attrs slots st props on-close
                                      input-ref pressed-out)]
    [:dialog d-attrs
     [:div (style/slot-attrs slots :panel)
      [:div (style/slot-attrs slots :input-wrap)
       [:input (merge (style/slot-attrs slots :input nil
                                        (cmd/build-input-attrs st props))
                      {:ref #(reset! input-ref %)
                       :on-change #(on-query (.. % -target -value))
                       :on-key-down on-key-down})]]
      (render-groups slots st groups props on-select)]]))

(defn- render-palette-view
  [st items {:keys [on-toggle] :as handlers}
   {:command/keys [hotkey?] :as props}]
  (r/with-let [input-ref (atom nil)
               pressed-out (atom false)
               hotkey-fn (atom nil)]
    (detach-hotkey! @hotkey-fn)
    (reset! hotkey-fn (attach-hotkey! hotkey? on-toggle))
    (render-palette-dom st items handlers props input-ref pressed-out)
    (finally (detach-hotkey! @hotkey-fn))))

(defn- rf-handlers
  [rf-id items {:keys [on-select] :as props}]
  {:on-toggle #(rf/dispatch-sync [::rf-cmd/toggle rf-id items props])
   :on-close #(rf/dispatch-sync [::rf-cmd/close rf-id props])
   :on-query #(rf/dispatch-sync [::rf-cmd/set-query rf-id % items props])
   :on-select (fn [{:item/keys [id] :as item}]
                (rf/dispatch-sync [::rf-cmd/select rf-id item props])
                (when on-select (on-select id item)))
   :on-key-down (fn [^js e]
                  (let [k (.-key e)]
                    (when (#{"ArrowDown" "ArrowUp" "Home" "End"
                             "Enter" "Escape"} k)
                      (.preventDefault e)
                      (rf/dispatch-sync
                       [::rf-cmd/key-down rf-id k items props]))))})

(defn- local-handlers
  [st-atom items {:keys [on-select on-open-change]}]
  {:on-toggle #(swap! st-atom cmd/toggle-palette items)
   :on-close #(do (swap! st-atom cmd/close-palette)
                  (when on-open-change (on-open-change false)))
   :on-query #(swap! st-atom cmd/set-query % items)
   :on-select (fn [{:item/keys [id] :as item}]
                (let [{:keys [state]} (cmd/select-item @st-atom item)]
                  (reset! st-atom state)
                  (when on-select (on-select id item))))
   :on-key-down (fn [^js e]
                  (let [{:keys [prevent-default? state item]}
                        (cmd/on-key-down @st-atom (.-key e) items)]
                    (when prevent-default? (.preventDefault e))
                    (reset! st-atom state)
                    (when (and item on-select)
                      (let [{:item/keys [id]} item]
                        (on-select id item)))))})

(defn- command-reframe
  [rf-id items {:command/keys [open?] :as props}]
  (r/with-let [_ (rf/dispatch-sync [::rf-cmd/init rf-id props])]
    (when (contains? props :command/open?)
      (rf/dispatch-sync
       [::rf-cmd/reconcile rf-id open? items props]))
    (let [st (or @(rf/subscribe [::rf-cmd/state rf-id])
                 (cmd/init-state props))]
      (render-palette-view st items (rf-handlers rf-id items props) props))
    (finally (rf/dispatch [::rf-cmd/dispose rf-id]))))

(defn- command-local
  [items {:command/keys [open?] :as props}]
  (r/with-let [st-atom (r/atom (cmd/init-state props))]
    (when (contains? props :command/open?)
      (let [cur @st-atom
            nxt (cmd/reconcile-external cur open? items)]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (render-palette-view @st-atom items (local-handlers st-atom items props)
                         props)))

(defn command-palette
  "Renders a fuzzy-search native <dialog> command palette."
  [{:command/keys [items] rf-id :rf/id :as props}]
  (let [items-vec (vec (or items []))]
    (if rf-id
      [command-reframe rf-id items-vec props]
      [command-local items-vec props])))
