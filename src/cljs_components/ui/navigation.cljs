(ns cljs-components.ui.navigation
  "Thin Reagent top-bar and native <dialog> navigation drawer."
  (:require [cljs-components.headless.navigation :as nav]
            [cljs-components.rf.navigation :as rf-nav]
            [cljs-components.style.core :as style]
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
  [slots item]
  [:<>
   (when-let [ico (:nav/icon item)]
     [:span (style/slot-attrs slots :icon {:aria-hidden "true"}) ico])
   [:span (style/slot-attrs slots :label) (:nav/label item)]
   (when-let [b (:nav/badge item)]
     [:small (style/slot-attrs slots :badge) b])])

(defn- drawer-links
  [slots items active-id on-select close! aria-label]
  [:nav (style/slot-attrs slots :nav nil {:aria-label aria-label})
   [:ul (style/slot-attrs slots :list)
    (for [item items]
      (let [id (:nav/id item)
            dis? (boolean (:nav/disabled? item))
            tag (if (:nav/href item) :a :button)
            attrs (merge (style/slot-attrs slots :link nil
                                           (nav/build-nav-link-attrs
                                            item active-id))
                         {:on-click (fn [^js e]
                                      (if dis?
                                        (.preventDefault e)
                                        (do (safe-call on-select id)
                                            (close!))))})]
        ^{:key (str id)}
        [:li [tag attrs (nav-item-body slots item)]]))]])

(defn- drawer-header
  [slots brand close!]
  [:div (style/slot-attrs slots :header)
   [:div (style/slot-attrs slots :brand) (or brand "Menu")]
   [:button (merge (style/slot-attrs slots :close-btn nil
                                     {:type "button"
                                      :auto-focus true
                                      :aria-label "Close navigation drawer"})
                   {:on-click close!})
    "×"]])

(defn- drawer-dialog-attrs
  [slots el-ref d-id open? label on-close close!]
  (merge (style/slot-attrs slots :dialog nil {:id d-id :aria-label label})
         {:ref (fn [el] (reset! el-ref el) (sync-native-dialog! el open?))
          :on-close #(safe-call on-close)
          :on-click (fn [^js e]
                      (when (identical? (.-target e) (.-currentTarget e))
                        (close!)))}))

(defn nav-drawer
  "Renders a native modal <dialog> navigation drawer (no redundant ARIA)."
  [{:keys [state items active-id brand footer on-select on-close] :as props}]
  (r/with-let [el-ref (atom nil)]
    (let [base-slots (style/resolve-slots props :nav-drawer state)
          dlg-cls (style/join-classes (:dialog base-slots) (:class props))
          slots (cond-> base-slots (seq dlg-cls) (assoc :dialog dlg-cls))
          open? (boolean (:nav/drawer-open? state))
          d-id (nav/drawer-id (:nav/id state))
          label (or (:nav/menu-label props) "Navigation")
          nav-lbl (or (:nav/drawer-aria-label props) "Drawer navigation")
          close! #(close-drawer-el! el-ref on-close)]
      [:dialog (drawer-dialog-attrs slots el-ref d-id open? label on-close
                                    close!)
       [:div (style/slot-attrs slots :panel)
        (drawer-header slots brand close!)
        (drawer-links slots items active-id on-select close! nav-lbl)
        (when footer [:div (style/slot-attrs slots :footer) footer])]])))

(defn- desktop-nav-list
  [slots items active-id on-select aria-label]
  [:nav (style/slot-attrs slots :nav nil {:aria-label aria-label})
   [:ul (style/slot-attrs slots :list)
    (for [item items]
      (let [id (:nav/id item)
            dis? (boolean (:nav/disabled? item))
            tag (if (:nav/href item) :a :button)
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
  [slots state props set-open!]
  (let [open? (boolean (:nav/drawer-open? state))]
    [:button (merge (style/slot-attrs slots :menu-btn nil
                                      (nav/build-menu-trigger-attrs
                                       state props))
                    {:on-click #(set-open! (not open?))})
     "☰"]))

(defn- scoped-drawer-props
  [props state items active-id on-select set-open!]
  (cond-> {:skin (:skin props)
           :state state
           :items items
           :active-id active-id
           :brand (:nav/brand props)
           :footer (:nav/drawer-footer props)
           :nav/menu-label (:nav/menu-label props)
           :nav/drawer-aria-label (:nav/drawer-aria-label props)
           :on-select on-select
           :on-close #(set-open! false)}
    (:nav/drawer-slots props) (assoc :slots (:nav/drawer-slots props))
    (:nav/drawer-slot-mode props)
    (assoc :slot-mode (:nav/drawer-slot-mode props))))

(defn- render-top-bar
  [state set-open! on-select props]
  (let [slots (style/resolve-slots props :top-bar state)
        items (vec (or (:nav/items props) []))
        active-id (if (contains? props :nav/active-id)
                    (:nav/active-id props)
                    (:nav/active-id state))
        brand (:nav/brand props)
        nav-lbl (or (:nav/aria-label props) "Primary navigation")
        d-props (scoped-drawer-props props state items active-id on-select
                                     set-open!)]
    [:header (style/slot-attrs slots :root)
     (top-bar-menu-btn slots state props set-open!)
     [nav-drawer d-props]
     [:div (style/slot-attrs slots :brand) (or brand "App")]
     (desktop-nav-list slots items active-id on-select nav-lbl)
     (when-let [actions (:nav/actions props)]
       [:div (style/slot-attrs slots :actions) actions])]))

(defn- top-bar-reframe
  [rf-id props]
  (r/with-let [_ (rf/dispatch-sync [::rf-nav/init rf-id props])]
    (let [st (or @(rf/subscribe [::rf-nav/state rf-id])
                 (nav/init-state props))
          set-open! #(do (rf/dispatch-sync
                          [::rf-nav/set-drawer-open rf-id % props])
                         (safe-call (:on-drawer-open-change props) %))
          on-sel #(do (rf/dispatch-sync [::rf-nav/select rf-id % props])
                      (safe-call (:on-select props) %))]
      (render-top-bar st set-open! on-sel props))
    (finally (rf/dispatch [::rf-nav/dispose rf-id]))))

(defn- top-bar-local
  [props]
  (r/with-let [st-atom (r/atom (nav/init-state props))
               last-ext (atom (:nav/drawer-open? props))]
    (when (contains? props :nav/drawer-open?)
      (let [ext (boolean (:nav/drawer-open? props))]
        (when (not= ext @last-ext)
          (reset! last-ext ext)
          (swap! st-atom nav/set-drawer-open ext))))
    (let [set-open! #(do (swap! st-atom nav/set-drawer-open %)
                         (safe-call (:on-drawer-open-change props) %))
          on-sel #(do (swap! st-atom nav/select-item %)
                      (safe-call (:on-select props) %))]
      (render-top-bar @st-atom set-open! on-sel props))))

(defn top-bar
  "Renders a responsive top bar with inline nav and modal <dialog> drawer."
  [props]
  (if-let [rf-id (:rf/id props)]
    [top-bar-reframe rf-id props]
    [top-bar-local props]))
