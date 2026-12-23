(ns cljs-components.ui.sidebar
  "Thin Reagent router-agnostic sidebar navigation list."
  (:require [cljs-components.headless.navigation :as nav]
            [cljs-components.rf.navigation :as rf-nav]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- sidebar-item-body
  [slots item]
  [:<>
   (when-let [ico (:nav/icon item)]
     [:span (style/slot-attrs slots :icon {:aria-hidden "true"}) ico])
   [:span (style/slot-attrs slots :label) (:nav/label item)]
   (when-let [m (:nav/meta item)]
     [:span (style/slot-attrs slots :meta) m])
   (when-let [b (:nav/badge item)]
     [:small (style/slot-attrs slots :badge) b])])

(defn- sidebar-item
  [slots item active-id on-sel]
  (let [id (:nav/id item)
        dis? (boolean (:nav/disabled? item))
        tag (if (:nav/href item) :a :button)
        attrs (merge (style/slot-attrs slots :link nil
                                       (nav/build-nav-link-attrs
                                        item active-id))
                     {:on-click (fn [^js e]
                                  (if dis?
                                    (.preventDefault e)
                                    (when on-sel (on-sel id))))})]
    ^{:key (str id)}
    [:li (style/slot-attrs slots :item)
     [tag attrs (sidebar-item-body slots item)]]))

(defn- render-sidebar
  [active-id on-sel props]
  (let [slots (style/resolve-slots props :sidebar {})
        items (vec (or (:nav/items props) []))
        list-tag (if (:nav/ordered? props) :ol :ul)
        aria-lbl (or (:nav/aria-label props) "Sidebar")]
    [:nav (style/slot-attrs slots :root nil {:aria-label aria-lbl})
     (into [list-tag (style/slot-attrs slots :list)]
           (map #(sidebar-item slots % active-id on-sel) items))]))

(defn- sidebar-reframe
  [rf-id props]
  (r/with-let [_ (rf/dispatch-sync [::rf-nav/init rf-id props])]
    (let [st (or @(rf/subscribe [::rf-nav/state rf-id])
                 (nav/init-state props))
          active-id (if (contains? props :nav/active-id)
                      (:nav/active-id props)
                      (:nav/active-id st))
          on-sel #(do (rf/dispatch-sync [::rf-nav/select rf-id % props])
                      (when-let [f (:on-select props)] (f %)))]
      (render-sidebar active-id on-sel props))
    (finally (rf/dispatch [::rf-nav/dispose rf-id]))))

(defn sidebar
  "Renders an accessible sidebar landmark (controlled or :rf/id)."
  [props]
  (if-let [rf-id (:rf/id props)]
    [sidebar-reframe rf-id props]
    (render-sidebar (:nav/active-id props) (:on-select props) props)))
