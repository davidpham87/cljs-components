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

(defmethod style/resolve-skin [:unstyled :text-input]
  [_ _ _]
  {:root ""})

(defmethod style/resolve-skin [:unstyled :text-field]
  [_ _ _]
  {:root ""
   :label ""
   :required ""
   :helper ""
   :control ""
   :prefix ""
   :input ""
   :clear-btn ""
   :toggle-btn ""
   :suffix ""
   :footer ""
   :error ""
   :counter ""})

(defmethod style/resolve-skin [:unstyled :textarea]
  [_ _ _]
  {:root ""})

(defmethod style/resolve-skin [:unstyled :code-input]
  [_ _ _]
  {:root ""
   :toolbar ""
   :format-label ""
   :actions ""
   :action-btn ""
   :editor-wrap ""
   :gutter ""
   :layer-wrap ""
   :highlight ""
   :input ""
   :diagnostics ""
   :diag-ok ""
   :diag-item ""})
