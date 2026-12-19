(ns cljs-components.style.unstyled
  "Built-in :unstyled skin emitting empty classes with semantic data hooks."
  (:require [cljs-components.style.core :as style]))

(defmethod style/resolve-skin [:unstyled :surface]
  [_ _ _]
  {:root ""
   :header ""
   :title ""
   :body ""})

(defmethod style/resolve-skin [:unstyled :swatch]
  [_ _ _]
  {:root ""
   :chip ""
   :label ""
   :value ""})
