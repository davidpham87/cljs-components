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

(defn- maybe-notify-active
  [props old-id new-id]
  (when (and (not= old-id new-id) (fn? (:on-change props)))
    ((:on-change props) new-id)))

(defn- tab-close-btn
  [slots item on-close]
  [:button (style/slot-attrs
            slots :close-btn nil
            {:type "button"
             :aria-label (str "Close " (:tab/label item))
             :on-click (fn [^js e]
                         (.stopPropagation e)
                         (on-close (:tab/id item)))})
   "×"])

(defn- tab-button
  [slots state item on-select on-key]
  (let [tid (:tab/id item)
        active? (= tid (:tabs/active-id state))
        on-close (:tab/on-close item)
        btn [:button
             (merge (style/slot-attrs slots :tab nil
                                      (h-tabs/build-tab-attrs state item))
                    {:on-click #(when-not (:tab/disabled? item)
                                  (on-select tid))
                     :on-key-down #(on-key %)})
             (:tab/label item)]]
    (if (fn? on-close)
      ^{:key (str tid)}
      [:div (style/slot-attrs slots :tab-wrap
                              {:data-state (if active? "active" "inactive")})
       btn (tab-close-btn slots item on-close)]
      (with-meta btn {:key (str tid)}))))

(defn- tabs-add-btn
  [slots props]
  (when-let [on-add (:on-add props)]
    (when (fn? on-add)
      [:button (style/slot-attrs
                slots :add-btn nil
                {:type "button"
                 :aria-label (or (:tabs/add-label props) "Add tab")
                 :on-click on-add})
       "+"])))

(defn- render-tabs-body
  [state items on-select on-key props]
  (let [slots (style/resolve-slots props :tabs state)
        orient (if (= :vertical (:tabs/orientation props))
                 "vertical"
                 "horizontal")]
    [:div (style/slot-attrs slots :root nil {:data-orientation orient})
     [:div (style/slot-attrs slots :tablist nil
                             (h-tabs/build-tablist-attrs state props))
      (map #(tab-button slots state % on-select on-key) items)
      (tabs-add-btn slots props)]
     (for [item items]
       ^{:key (str "p-" (:tab/id item))}
       [:div (style/slot-attrs slots :panel nil
                               (h-tabs/build-panel-attrs state item))
        [:div (style/slot-attrs slots :panel-body)
         (:tab/content item)]])]))

(defn- tabs-rf-key!
  [rf-id st items orient props ^js e]
  (let [res (h-tabs/on-key-down st items (.-key e) orient)]
    (when (:prevent-default? res)
      (.preventDefault e)
      (rf/dispatch-sync
       [::rf-tabs/key-down rf-id (.-key e) orient items props])
      (maybe-notify-active props (:tabs/active-id st)
                           (:tabs/active-id (:state res)))
      (focus-tab! (:tabs/id st) (:focus-id res)))))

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
                      (maybe-notify-active props (:tabs/active-id st) %))
          on-key #(tabs-rf-key! rf-id st items orient props %)]
      (render-tabs-body st items on-sel on-key props))
    (finally (rf/dispatch [::rf-tabs/dispose rf-id]))))

(defn- tabs-local-key!
  [st-atom items orient props ^js e]
  (let [cur @st-atom
        res (h-tabs/on-key-down cur items (.-key e) orient)]
    (when (:prevent-default? res)
      (.preventDefault e)
      (reset! st-atom (:state res))
      (maybe-notify-active props (:tabs/active-id cur)
                           (:tabs/active-id (:state res)))
      (focus-tab! (:tabs/id cur) (:focus-id res)))))

(defn- tabs-local
  [items props]
  (r/with-let [st-atom (r/atom (h-tabs/init-state props))]
    (when (contains? props :tabs/active-id)
      (let [cur @st-atom
            nxt (h-tabs/reconcile-external cur items (:tabs/active-id props))]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (let [orient (:tabs/orientation props)
          on-sel #(let [cur @st-atom
                        nxt (swap! st-atom h-tabs/select-tab items %)]
                    (maybe-notify-active props (:tabs/active-id cur)
                                         (:tabs/active-id nxt)))
          on-key #(tabs-local-key! st-atom items orient props %)]
      (render-tabs-body @st-atom items on-sel on-key props))))

(defn tabs
  "Renders an APG tablist (supports :auto/:manual, close/add, or :rf/id)."
  [props]
  (let [items (vec (or (:tabs/items props) []))]
    (if-let [rf-id (:rf/id props)]
      [tabs-reframe rf-id items props]
      [tabs-local items props])))

(defn- nav-tab-li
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
     [tag attrs
      [:span (style/slot-attrs slots :label) (:nav/label item)]
      (when-let [b (:nav/badge item)]
        [:small (style/slot-attrs slots :badge) b])]]))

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
