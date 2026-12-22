(ns cljs-components.ui.tabs
  "Thin Reagent WAI-ARIA tabs and semantic nav-tabs components."
  (:require [cljs-components.headless.navigation :as nav]
            [cljs-components.headless.tabs :as h-tabs]
            [cljs-components.rf.tabs :as rf-tabs]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- focus-tab!
  [group-id tab-id]
  (when (and tab-id (exists? js/document))
    (when-let [el (.getElementById js/document
                                   (h-tabs/tab-dom-id group-id tab-id))]
      (.focus el))))

(defn- tab-button
  [slots state item on-select on-key]
  ^{:key (str (:tab/id item))}
  [:button
   (merge (style/slot-attrs slots :tab nil (h-tabs/build-tab-attrs state item))
          {:on-click #(when-not (:tab/disabled? item)
                        (on-select (:tab/id item)))
           :on-key-down #(on-key %)})
   (:tab/label item)])

(defn- render-tabs-body
  [state items on-select on-key props]
  (let [slots (style/resolve-slots props :tabs state)
        orient (if (= :vertical (:tabs/orientation props))
                 "vertical"
                 "horizontal")]
    [:div (style/slot-attrs slots :root nil {:data-orientation orient})
     [:div (style/slot-attrs slots :tablist nil
                             (h-tabs/build-tablist-attrs state props))
      (map #(tab-button slots state % on-select on-key) items)]
     (for [item items]
       ^{:key (str "p-" (:tab/id item))}
       [:div (style/slot-attrs slots :panel nil
                               (h-tabs/build-panel-attrs state item))
        [:div (style/slot-attrs slots :panel-body)
         (:tab/content item)]])]))

(defn- tabs-reframe
  [rf-id items props]
  (r/with-let [_ (rf/dispatch-sync [::rf-tabs/init rf-id props])]
    (when (contains? props :tabs/active-id)
      (rf/dispatch-sync
       [::rf-tabs/reconcile rf-id (:tabs/active-id props) items props]))
    (let [st (or @(rf/subscribe [::rf-tabs/state rf-id])
                 (h-tabs/init-state props))
          orient (:tabs/orientation props)
          on-sel #(do (rf/dispatch-sync [::rf-tabs/select rf-id % items props])
                      (when-let [f (:on-change props)] (f %)))
          on-key (fn [^js e]
                   (let [res (h-tabs/on-key-down st items (.-key e) orient)]
                     (when (:prevent-default? res)
                       (.preventDefault e)
                       (rf/dispatch-sync
                        [::rf-tabs/key-down rf-id (.-key e) orient items props])
                       (focus-tab! (:tabs/id st) (:focus-id res)))))]
      (render-tabs-body st items on-sel on-key props))
    (finally (rf/dispatch [::rf-tabs/dispose rf-id]))))

(defn- tabs-local
  [items props]
  (r/with-let [st-atom (r/atom (h-tabs/init-state props))]
    (when (contains? props :tabs/active-id)
      (let [cur @st-atom
            nxt (h-tabs/reconcile-external cur items (:tabs/active-id props))]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (let [orient (:tabs/orientation props)
          on-sel #(let [nxt (swap! st-atom h-tabs/select-tab items %)]
                    (when-let [f (:on-change props)]
                      (f (:tabs/active-id nxt))))
          on-key (fn [^js e]
                   (let [cur @st-atom
                         res (h-tabs/on-key-down cur items (.-key e) orient)]
                     (when (:prevent-default? res)
                       (.preventDefault e)
                       (reset! st-atom (:state res))
                       (focus-tab! (:tabs/id cur) (:focus-id res)))))]
      (render-tabs-body @st-atom items on-sel on-key props))))

(defn tabs
  "Renders an APG tablist (supports :auto/:manual, controlled, or :rf/id)."
  [props]
  (let [items (vec (or (:tabs/items props) []))]
    (if-let [rf-id (:rf/id props)]
      [tabs-reframe rf-id items props]
      [tabs-local items props])))

(defn- nav-tab-li
  [slots item active-id on-sel]
  (let [id (:nav/id item)
        tag (if (:nav/href item) :a :button)
        attrs (merge (style/slot-attrs slots :link nil
                                       (nav/build-nav-link-attrs
                                        item active-id))
                     {:on-click #(when (and on-sel
                                            (not (:nav/disabled? item)))
                                   (on-sel id))})]
    ^{:key (str id)}
    [:li (style/slot-attrs slots :item)
     [tag attrs (:nav/label item)]]))

(defn nav-tabs
  "Renders semantic page-navigation tabs using <nav> and aria-current=page."
  [props]
  (let [slots (style/resolve-slots props :nav-tabs {})
        items (vec (or (:nav/items props) []))
        active-id (:nav/active-id props)
        on-sel (:on-select props)
        aria-lbl (or (:nav/aria-label props) "Section navigation")]
    [:nav (style/slot-attrs slots :root nil {:aria-label aria-lbl})
     [:ul (style/slot-attrs slots :list)
      (map #(nav-tab-li slots % active-id on-sel) items)]]))
