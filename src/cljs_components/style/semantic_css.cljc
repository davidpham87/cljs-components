(ns cljs-components.style.semantic-css
  "Built-in :semantic-css skin using .cc-* classes driven by --cc-* tokens."
  (:require [cljs-components.style.core :as style]))

(defmethod style/resolve-skin [:semantic-css :surface]
  [_ _ _]
  {:root "cc-surface"
   :header "cc-surface-header"
   :title "cc-surface-title"
   :body "cc-surface-body"})

(defmethod style/resolve-skin [:semantic-css :swatch]
  [_ _ _]
  {:root "cc-swatch"
   :chip "cc-swatch-chip"
   :label "cc-swatch-label"
   :value "cc-swatch-value"})
