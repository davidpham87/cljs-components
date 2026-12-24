(ns cljs-components.ui.sidebar
  "Thin Reagent router-agnostic sidebar navigation list."
  (:require [cljs-components.headless.navigation :as nav]
            [cljs-components.rf.navigation :as rf-nav]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- sidebar-item-body
  [slots {:nav/keys [icon label badge] meta-text :nav/meta}]
  [:<>
   (when icon
     [:span (style/slot-attrs slots :icon {:aria-hidden "true"}) icon])
   [:span (style/slot-attrs slots :label) label]
   (when meta-text
     [:span (style/slot-attrs slots :meta) meta-text])
   (when badge
     [:small (style/slot-attrs slots :badge) badge])])

(defn- sidebar-item
  [slots {:nav/keys [id disabled? href] :as item} active-id on-sel]
  (let [dis? (boolean disabled?)
        tag (if href :a :button)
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
  [active-id on-sel {:nav/keys [items ordered? aria-label] :as props}]
  (let [slots (style/resolve-slots props :sidebar {})
        list-tag (if ordered? :ol :ul)
        aria-lbl (or aria-label "Sidebar")]
    [:nav (style/slot-attrs slots :root nil {:aria-label aria-lbl})
     (into [list-tag (style/slot-attrs slots :list)]
           (map #(sidebar-item slots % active-id on-sel)
                (vec (or items []))))]))

(defn- sidebar-reframe
  [rf-id {ext-active :nav/active-id :keys [on-select] :as props}]
  (r/with-let [_ (rf/dispatch-sync [::rf-nav/init rf-id props])]
    (let [st (or @(rf/subscribe [::rf-nav/state rf-id])
                 (nav/init-state props))
          active-id (if (contains? props :nav/active-id)
                      ext-active
                      (:nav/active-id st))
          on-sel #(do (rf/dispatch-sync [::rf-nav/select rf-id % props])
                      (when on-select (on-select %)))]
      (render-sidebar active-id on-sel props))
    (finally (rf/dispatch [::rf-nav/dispose rf-id]))))

(defn sidebar
  "Renders an accessible sidebar landmark (controlled or :rf/id)."
  [{rf-id :rf/id active-id :nav/active-id :keys [on-select] :as props}]
  (if rf-id
    [sidebar-reframe rf-id props]
    (render-sidebar active-id on-select props)))
