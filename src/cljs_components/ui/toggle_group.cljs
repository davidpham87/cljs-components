(ns cljs-components.ui.toggle-group
  "Thin Reagent adapter for segmented toggle-group with roving focus and RTL."
  (:require [cljs-components.headless.toggle-group :as tg]
            [cljs-components.rf.toggle-group :as rf-tg]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- focus-item!
  [gid opt-key]
  (when (and opt-key (exists? js/document))
    (when-let [^js el (.getElementById js/document
                                       (tg/option-dom-id gid opt-key))]
      (.focus el))))

(defn- render-item
  [slots st norm-opts opt on-toggle on-key props]
  (let [ok (:option/key opt)
        sel? (tg/selected? st (:option/value opt))
        s-attr {:data-state (if sel? "on" "off")}
        attrs (merge (style/slot-attrs slots :item s-attr)
                     (tg/build-item-attrs st norm-opts opt props)
                     {:on-click #(on-toggle ok)
                      :on-key-down on-key})]
    ^{:key ok}
    [:button attrs (:option/label opt)]))

(defn- render-body
  [st norm-opts on-toggle on-key props]
  (let [slots (style/resolve-slots props :toggle-group st)
        orient (if (= :vertical (:toggle-group/orientation props))
                 "vertical" "horizontal")]
    [:div (merge (style/slot-attrs slots :root {:data-orientation orient})
                 (tg/build-group-attrs st props))
     (doall
      (map #(render-item slots st norm-opts % on-toggle on-key props)
           norm-opts))]))

(defn- tg-rf-key!
  [rf-id st norm-opts props ^js e]
  (let [k (.-key e)]
    (when (#{"ArrowLeft" "ArrowRight" "ArrowUp" "ArrowDown" "Home" "End"} k)
      (let [res (tg/on-key-down st norm-opts k props)]
        (when (:prevent-default? res)
          (.preventDefault e)
          (rf/dispatch-sync [::rf-tg/key-down rf-id k norm-opts props])
          (focus-item! (:toggle-group/id st) (:focus-key res)))))))

(defn- toggle-group-reframe
  [rf-id norm-opts props]
  (r/with-let [_ (rf/dispatch-sync [::rf-tg/init rf-id props])]
    (when (contains? props :toggle-group/value)
      (rf/dispatch-sync [::rf-tg/reconcile rf-id
                         (:toggle-group/value props) props]))
    (let [st (or @(rf/subscribe [::rf-tg/state rf-id]) (tg/init-state props))
          on-tog #(rf/dispatch-sync [::rf-tg/toggle rf-id % norm-opts props])
          on-key #(tg-rf-key! rf-id st norm-opts props %)]
      (render-body st norm-opts on-tog on-key props))
    (finally (rf/dispatch [::rf-tg/dispose rf-id]))))

(defn- tg-local-key!
  [st-atom norm-opts props ^js e]
  (let [k (.-key e)]
    (when (#{"ArrowLeft" "ArrowRight" "ArrowUp" "ArrowDown" "Home" "End"} k)
      (let [old @st-atom
            res (tg/on-key-down old norm-opts k props)]
        (when (:prevent-default? res)
          (.preventDefault e)
          (reset! st-atom (:state res))
          (when (and (not= (:toggle-group/value old)
                           (:toggle-group/value (:state res)))
                     (fn? (:on-change props)))
            ((:on-change props) (:toggle-group/value (:state res))))
          (focus-item! (:toggle-group/id old) (:focus-key res)))))))

(defn- toggle-group-local
  [norm-opts props]
  (r/with-let [st-atom (r/atom (tg/init-state props))]
    (when (contains? props :toggle-group/value)
      (let [cur @st-atom
            nxt (tg/reconcile-external cur (:toggle-group/value props))]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (let [on-tog (fn [k]
                   (let [nxt (swap! st-atom tg/toggle-key norm-opts k)]
                     (when-let [f (:on-change props)]
                       (f (:toggle-group/value nxt)))))
          on-key #(tg-local-key! st-atom norm-opts props %)]
      (render-body @st-atom norm-opts on-tog on-key props))))

(defn toggle-group
  "Renders a segmented toggle group (Controlled or Re-frame via :rf/id)."
  [props]
  (let [norm-opts (tg/normalize-options (:toggle-group/options props))]
    (if-let [rf-id (:rf/id props)]
      [toggle-group-reframe rf-id norm-opts props]
      [toggle-group-local norm-opts props])))
