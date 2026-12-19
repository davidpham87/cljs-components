(ns cljs-components.storybook.bridge
  "Interop helpers adapting Reagent components and theme FX for Storybook."
  (:require [cljs-components.theme :as theme]
            [reagent.core :as r]))

(defn- js-props->clj
  [props]
  (let [base (js->clj props :keywordize-keys true)]
    (cond-> base
      (string? (:skin base)) (update :skin keyword)
      (string? (:theme base)) (update :theme keyword))))

(defn reagent->react
  "Wraps a Reagent fn [props] as a React component for Storybook CSF3."
  [reagent-fn]
  (r/reactify-component
   (fn [js-props]
     [reagent-fn (js-props->clj js-props)])))

(defn apply-theme!
  "JS-callable helper for Storybook toolbar decorator."
  [theme-id]
  (let [kw (if (keyword? theme-id)
             theme-id
             (keyword (or theme-id "system")))]
    (theme/apply-theme-fx! {:theme/id kw :theme/persist? false})))
