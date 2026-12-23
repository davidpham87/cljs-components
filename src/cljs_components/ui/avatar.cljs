(ns cljs-components.ui.avatar
  "Thin Reagent adapter for avatar with image fallback and status dot."
  (:require [cljs-components.headless.avatar :as av]
            [cljs-components.style.core :as style]
            [reagent.core :as r]))

(defn- render-avatar
  [props failed-src]
  (let [src (:avatar/src props)
        show-img? (and (some? src) (not= "" src) (not= src @failed-src))
        meta-map (av/normalize-props props)
        slots (style/resolve-slots props :avatar (assoc meta-map
                                                        :img-ok? show-img?))
        root-a (av/build-root-attrs meta-map show-img?)
        alt (or (:avatar/alt props) (:avatar/name props) "Avatar")]
    [:span (style/slot-attrs slots :root root-a)
     (if show-img?
       [:img (style/slot-attrs slots :image root-a
                               {:src src :alt alt
                                :on-error #(reset! failed-src src)})]
       [:span (style/slot-attrs slots :fallback root-a
                                {:role "img" :aria-label alt})
        (:avatar/initials meta-map)])
     (when-let [st (:avatar/status meta-map)]
       [:span (style/slot-attrs slots :status nil
                                (av/build-status-attrs st))])]))

(defn avatar
  "Renders an avatar with initials fallback on missing/errored image."
  [_props]
  (let [failed-src (r/atom nil)]
    (fn [props]
      (render-avatar props failed-src))))
