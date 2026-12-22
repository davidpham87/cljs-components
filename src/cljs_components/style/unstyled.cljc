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

(defmethod style/resolve-skin [:unstyled :button] [_ _ _] {:root ""})
(defmethod style/resolve-skin [:unstyled :help-button] [_ _ _] {:root ""})
(defmethod style/resolve-skin [:unstyled :badge] [_ _ _] {:root ""})
(defmethod style/resolve-skin [:unstyled :label] [_ _ _] {:root ""})

(defmethod style/resolve-skin [:unstyled :select]
  [_ _ _]
  {:root "" :label "" :helper "" :input "" :error ""})

(defmethod style/resolve-skin [:unstyled :alert]
  [_ _ _]
  {:root "" :title "" :description "" :body "" :footer ""})

(defmethod style/resolve-skin [:unstyled :progress]
  [_ _ _]
  {:root "" :header "" :label "" :value "" :track "" :fill ""})

(defmethod style/resolve-skin [:unstyled :card]
  [_ _ _]
  {:root "" :heading "" :trigger "" :icon "" :body ""})

(defmethod style/resolve-skin [:unstyled :table]
  [_ _ _]
  {:container "" :table "" :caption "" :thead "" :tbody ""
   :tr "" :th "" :sort-btn "" :td ""})

(defmethod style/resolve-skin [:unstyled :kv-list]
  [_ _ _]
  {:root "" :title "" :list "" :row "" :key "" :value ""})

(defmethod style/resolve-skin [:unstyled :code-view]
  [_ _ _]
  {:root "" :code ""})
