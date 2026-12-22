(ns cljs-components.ui.navigation
  "Thin Reagent top-bar and native <dialog> navigation drawer."
  (:require [cljs-components.headless.navigation :as nav]
            [cljs-components.rf.navigation :as rf-nav]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- sync-native-dialog!
  [^js el open?]
  (when el
    (let [is-open? (boolean (.-open el))]
      (cond
        (and open? (not is-open?) (fn? (.-showModal el)))
        (.showModal el)
        (and (not open?) is-open? (fn? (.-close el)))
        (.close el)))))

(defn- drawer-links
  [slots items active-id on-select on-close]
  [:nav (style/slot-attrs slots :nav nil {:aria-label "Primary"})
   [:ul (style/slot-attrs slots :list)
    (for [item items]
      (let [id (:nav/id item)
            tag (if (:nav/href item) :a :button)
            attrs (merge (style/slot-attrs slots :link nil
                                           (nav/build-nav-link-attrs
                                            item active-id))
                         {:on-click #(do (when on-select (on-select id))
                                         (on-close))})]
        ^{:key (str id)}
        [:li [tag attrs (:nav/label item)]]))]])

(defn- drawer-header
  [slots brand on-close]
  [:div (style/slot-attrs slots :header)
   [:div (style/slot-attrs slots :brand) (or brand "Menu")]
   [:button (merge (style/slot-attrs slots :close-btn nil
                                     {:type "button"
                                      :auto-focus true
                                      :aria-label "Close navigation drawer"})
                   {:on-click #(when on-close (on-close))})
    "×"]])

(defn- drawer-dialog-attrs
  [slots d-id open? label on-close]
  (merge (style/slot-attrs slots :dialog nil {:id d-id :aria-label label})
         {:ref #(sync-native-dialog! % open?)
          :on-cancel #(when on-close (on-close))
          :on-close #(when on-close (on-close))
          :on-click (fn [^js e]
                      (when (and on-close
                                 (identical? (.-target e)
                                             (.-currentTarget e)))
                        (on-close)))}))

(defn nav-drawer
  "Renders a native modal <dialog> navigation drawer (no redundant ARIA)."
  [{:keys [state items active-id brand footer on-select on-close] :as props}]
  (let [slots (style/resolve-slots props :nav-drawer state)
        open? (boolean (:nav/drawer-open? state))
        d-id (nav/drawer-id (:nav/id state))
        label (or (:nav/menu-label props) "Navigation")]
    [:dialog (drawer-dialog-attrs slots d-id open? label on-close)
     [:div (style/slot-attrs slots :panel)
      (drawer-header slots brand on-close)
      (drawer-links slots items active-id on-select on-close)
      (when footer [:div (style/slot-attrs slots :footer) footer])]]))

(defn- desktop-nav-list
  [slots items active-id on-select]
  [:nav (style/slot-attrs slots :nav nil {:aria-label "Primary"})
   [:ul (style/slot-attrs slots :list)
    (for [item items]
      (let [id (:nav/id item)
            tag (if (:nav/href item) :a :button)
            attrs (merge (style/slot-attrs slots :link nil
                                           (nav/build-nav-link-attrs
                                            item active-id))
                         {:on-click #(when on-select (on-select id))})]
        ^{:key (str id)}
        [:li [tag attrs (:nav/label item)]]))]])

(defn- top-bar-menu-btn
  [slots state props set-open!]
  (let [open? (boolean (:nav/drawer-open? state))]
    [:button (merge (style/slot-attrs slots :menu-btn nil
                                      (nav/build-menu-trigger-attrs
                                       state props))
                    {:on-click #(set-open! (not open?))})
     "☰"]))

(defn- render-top-bar
  [state set-open! on-select props]
  (let [slots (style/resolve-slots props :top-bar state)
        items (vec (or (:nav/items props) []))
        active-id (if (contains? props :nav/active-id)
                    (:nav/active-id props)
                    (:nav/active-id state))
        brand (:nav/brand props)
        d-props (assoc props :state state :items items :active-id active-id
                       :brand brand :footer (:nav/drawer-footer props)
                       :on-select on-select :on-close #(set-open! false))]
    [:header (style/slot-attrs slots :root)
     (top-bar-menu-btn slots state props set-open!)
     [nav-drawer d-props]
     [:div (style/slot-attrs slots :brand) (or brand "App")]
     (desktop-nav-list slots items active-id on-select)
     (when-let [actions (:nav/actions props)]
       [:div (style/slot-attrs slots :actions) actions])]))

(defn- top-bar-reframe
  [rf-id props]
  (r/with-let [_ (rf/dispatch-sync [::rf-nav/init rf-id props])]
    (let [st (or @(rf/subscribe [::rf-nav/state rf-id])
                 (nav/init-state props))
          set-open! #(rf/dispatch-sync
                      [::rf-nav/set-drawer-open rf-id % props])
          on-sel #(do (rf/dispatch-sync [::rf-nav/select rf-id % props])
                      (when-let [f (:on-select props)] (f %)))]
      (render-top-bar st set-open! on-sel props))
    (finally (rf/dispatch [::rf-nav/dispose rf-id]))))

(defn- top-bar-local
  [props]
  (r/with-let [st-atom (r/atom (nav/init-state props))]
    (let [set-open! #(swap! st-atom nav/set-drawer-open %)
          on-sel #(do (swap! st-atom nav/select-item %)
                      (when-let [f (:on-select props)] (f %)))]
      (render-top-bar @st-atom set-open! on-sel props))))

(defn top-bar
  "Renders a responsive top bar with inline nav and modal <dialog> drawer."
  [props]
  (if-let [rf-id (:rf/id props)]
    [top-bar-reframe rf-id props]
    [top-bar-local props]))
