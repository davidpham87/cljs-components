(ns cljs-components.ui.navigation
  "Thin Reagent top-bar and native <dialog> navigation drawer."
  (:require [cljs-components.headless.navigation :as nav]
            [cljs-components.rf.navigation :as rf-nav]
            [cljs-components.style.core :as style]
            [cljs-components.ui.icons :as icons]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- safe-call
  [f & args]
  (when (fn? f) (apply f args)))

(defn- sync-native-dialog!
  [^js el open?]
  (when el
    (let [is-open? (boolean (.-open el))]
      (cond
        (and open? (not is-open?) (fn? (.-showModal el)))
        (.showModal el)
        (and (not open?) is-open? (fn? (.-close el)))
        (.close el)))))

(defn- close-drawer-el!
  [el-ref on-close]
  (if-let [el @el-ref]
    (if (and (.-open el) (fn? (.-close el)))
      (.close el)
      (safe-call on-close))
    (safe-call on-close)))

(defn- nav-item-body
  [slots {:nav/keys [icon label badge]}]
  [:<>
   (when icon
     [:span (style/slot-attrs slots :icon {:aria-hidden "true"}) icon])
   [:span (style/slot-attrs slots :label) label]
   (when badge
     [:small (style/slot-attrs slots :badge) badge])])

(defn- drawer-expand-btn
  [slots nav-id item expanded? on-toggle]
  (let [attrs (merge (style/slot-attrs
                      slots :toggle nil
                      (nav/build-expand-btn-attrs nav-id item expanded?))
                     {:on-click (fn [^js e]
                                  (.stopPropagation e)
                                  (safe-call on-toggle (:nav/id item)))})]
    [:button attrs
     (if expanded?
       [icons/chevron-down {:size 16}]
       [icons/chevron-right {:size 16}])]))

(defn- drawer-item-link
  [slots {:nav/keys [id disabled? href] :as item} active-id on-select close!]
  (let [dis? (boolean disabled?)
        tag (if href :a :button)
        attrs (merge (style/slot-attrs slots :link nil
                                       (nav/build-nav-link-attrs
                                        item active-id))
                     {:on-click (fn [^js e]
                                  (if dis?
                                    (.preventDefault e)
                                    (do (safe-call on-select id)
                                        (close!))))})]
    [tag attrs (nav-item-body slots item)]))

(declare render-drawer-item)

(defn- drawer-child-group
  [slots nav-id item depth ctx]
  (let [{:keys [expanded]} ctx]
    (when (and (nav/has-children? item) (contains? expanded (:nav/id item)))
      (into [:ul (style/slot-attrs slots :group nil
                                   {:id (nav/group-id nav-id (:nav/id item))})]
            (mapv #(render-drawer-item slots nav-id % (inc depth) ctx)
                  (:nav/children item))))))

(defn- render-drawer-item
  [slots nav-id {:nav/keys [id] :as item} depth
   {:keys [active-id expanded on-select on-toggle close!] :as ctx}]
  (let [branch? (nav/has-children? item)
        exp? (and branch? (contains? expanded id))]
    ^{:key (str id)}
    [:li
     [:div (style/slot-attrs slots :item {:data-depth (str depth)})
      (when branch?
        (drawer-expand-btn slots nav-id item exp? on-toggle))
      (drawer-item-link slots item active-id on-select close!)]
     (drawer-child-group slots nav-id item depth ctx)]))

(defn- drawer-links
  [slots nav-id items ctx aria-label]
  [:nav (style/slot-attrs slots :nav nil {:aria-label aria-label})
   (into [:ul (style/slot-attrs slots :list)]
         (mapv #(render-drawer-item slots nav-id % 0 ctx) items))])

(defn- drawer-header
  [slots brand close!]
  [:div (style/slot-attrs slots :header)
   [:div (style/slot-attrs slots :brand) (or brand "Menu")]
   [:button (merge (style/slot-attrs slots :close-btn nil
                                     {:type "button"
                                      :auto-focus true
                                      :aria-label "Close navigation drawer"})
                   {:on-click close!})
    [icons/x {:size 18}]]])

(defn- drawer-dialog-attrs
  [slots el-ref d-id open? label on-close close!]
  (merge (style/slot-attrs slots :dialog nil {:id d-id :aria-label label})
         {:ref (fn [el] (reset! el-ref el) (sync-native-dialog! el open?))
          :on-close #(safe-call on-close)
          :on-click (fn [^js e]
                      (when (identical? (.-target e) (.-currentTarget e))
                        (close!)))}))

(defn- resolve-drawer-expanded
  [props state local-exp]
  (cond
    (contains? props :expanded) (set (or (:expanded props) #{}))
    (contains? props :on-toggle-expanded) (nav/expanded-ids state)
    :else @local-exp))

(defn- drawer-toggle-fn
  [{:keys [on-toggle-expanded]} local-exp]
  (fn [item-id]
    (if on-toggle-expanded
      (on-toggle-expanded item-id)
      (swap! local-exp #(if (contains? % item-id)
                          (disj % item-id)
                          (conj % item-id))))))

(defn- resolve-drawer-slots
  [{cls :class :as props} state]
  (let [base-slots (style/resolve-slots props :nav-drawer state)
        dlg-cls (style/join-classes (:dialog base-slots) cls)]
    (cond-> base-slots (seq dlg-cls) (assoc :dialog dlg-cls))))

(defn- drawer-ctx
  [props state local-exp close!]
  {:active-id (:active-id props)
   :expanded (resolve-drawer-expanded props state local-exp)
   :on-select (:on-select props)
   :on-toggle (drawer-toggle-fn props local-exp)
   :close! close!})

(defn nav-drawer
  "Renders a native modal <dialog> navigation drawer with optional tree nav."
  [{:keys [state items brand footer on-close]
    :nav/keys [menu-label drawer-aria-label default-expanded] :as props}]
  (r/with-let [el-ref (atom nil)
               local-exp (r/atom (set (or default-expanded
                                          (:nav/expanded state) #{})))]
    (let [{nav-id :nav/id open? :nav/drawer-open?} state
          slots (resolve-drawer-slots props state)
          close! #(close-drawer-el! el-ref on-close)
          ctx (drawer-ctx props state local-exp close!)
          lbl (or menu-label "Navigation")
          aria (or drawer-aria-label "Drawer navigation")]
      [:dialog (drawer-dialog-attrs slots el-ref (nav/drawer-id nav-id)
                                    (boolean open?) lbl on-close close!)
       [:div (style/slot-attrs slots :panel)
        (drawer-header slots brand close!)
        (drawer-links slots nav-id items ctx aria)
        (when footer [:div (style/slot-attrs slots :footer) footer])]])))

(defn- desktop-nav-list
  [slots items active-id on-select aria-label]
  [:nav (style/slot-attrs slots :nav nil {:aria-label aria-label})
   [:ul (style/slot-attrs slots :list)
    (for [{:nav/keys [id disabled? href] :as item} items]
      (let [dis? (boolean disabled?)
            tag (if href :a :button)
            attrs (merge (style/slot-attrs slots :link nil
                                           (nav/build-nav-link-attrs
                                            item active-id))
                         {:on-click (fn [^js e]
                                      (if dis?
                                        (.preventDefault e)
                                        (safe-call on-select id)))})]
        ^{:key (str id)}
        [:li [tag attrs (nav-item-body slots item)]]))]])

(defn- top-bar-menu-btn
  [slots {:nav/keys [drawer-open?] :as state} props set-open!]
  [:button (merge (style/slot-attrs slots :menu-btn nil
                                    (nav/build-menu-trigger-attrs
                                     state props))
                  {:on-click #(set-open! (not (boolean drawer-open?)))})
   [icons/menu {:size 18}]])

(defn- scoped-drawer-props
  [{:keys [skin] :nav/keys [brand drawer-footer menu-label drawer-aria-label
                            drawer-slots drawer-slot-mode default-expanded]}
   state items active-id on-select set-open! on-toggle-exp]
  (cond-> {:skin skin :state state :items items :active-id active-id
           :brand brand :footer drawer-footer
           :nav/menu-label menu-label
           :nav/drawer-aria-label drawer-aria-label
           :nav/default-expanded default-expanded
           :expanded (nav/expanded-ids state)
           :on-toggle-expanded on-toggle-exp
           :on-select on-select :on-close #(set-open! false)}
    drawer-slots (assoc :slots drawer-slots)
    drawer-slot-mode (assoc :slot-mode drawer-slot-mode)))

(defn- render-top-bar
  [state set-open! on-select on-toggle-exp
   {:nav/keys [items brand aria-label actions] ext-active :nav/active-id
    :as props}]
  (let [slots (style/resolve-slots props :top-bar state)
        v-items (vec (or items []))
        active-id (if (contains? props :nav/active-id)
                    ext-active
                    (:nav/active-id state))
        nav-lbl (or aria-label "Primary navigation")
        d-props (scoped-drawer-props props state v-items active-id on-select
                                     set-open! on-toggle-exp)]
    [:header (style/slot-attrs slots :root)
     (top-bar-menu-btn slots state props set-open!)
     [nav-drawer d-props]
     [:div (style/slot-attrs slots :brand) (or brand "App")]
     (desktop-nav-list slots v-items active-id on-select nav-lbl)
     (when actions
       [:div (style/slot-attrs slots :actions) actions])]))

(defn- top-bar-reframe
  [rf-id {:keys [on-drawer-open-change on-select on-toggle-expanded]
          :as props}]
  (r/with-let [_ (rf/dispatch-sync [::rf-nav/init rf-id props])]
    (let [st (or @(rf/subscribe [::rf-nav/state rf-id])
                 (nav/init-state props))
          set-open! #(do (rf/dispatch-sync
                          [::rf-nav/set-drawer-open rf-id % props])
                         (safe-call on-drawer-open-change %))
          on-sel #(do (rf/dispatch-sync [::rf-nav/select rf-id % props])
                      (safe-call on-select %))
          on-tog #(do (rf/dispatch-sync
                       [::rf-nav/toggle-expanded rf-id % props])
                      (safe-call on-toggle-expanded %))]
      (render-top-bar st set-open! on-sel on-tog props))
    (finally (rf/dispatch [::rf-nav/dispose rf-id]))))

(defn- top-bar-local
  [{ext-open :nav/drawer-open?
    :keys [on-drawer-open-change on-select on-toggle-expanded] :as props}]
  (r/with-let [st-atom (r/atom (nav/init-state props))
               last-ext (atom ext-open)]
    (when (contains? props :nav/drawer-open?)
      (let [ext (boolean ext-open)]
        (when (not= ext @last-ext)
          (reset! last-ext ext)
          (swap! st-atom nav/set-drawer-open ext))))
    (let [set-open! #(do (swap! st-atom nav/set-drawer-open %)
                         (safe-call on-drawer-open-change %))
          on-sel #(do (swap! st-atom nav/select-item %)
                      (safe-call on-select %))
          on-tog #(do (swap! st-atom nav/toggle-expanded %)
                      (safe-call on-toggle-expanded %))]
      (render-top-bar @st-atom set-open! on-sel on-tog props))))

(defn top-bar
  "Renders a responsive top bar with inline nav and modal <dialog> drawer."
  [{rf-id :rf/id :as props}]
  (if rf-id
    [top-bar-reframe rf-id props]
    [top-bar-local props]))
