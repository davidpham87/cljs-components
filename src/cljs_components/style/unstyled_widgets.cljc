(ns cljs-components.style.unstyled-widgets
  "Built-in :unstyled skins for Widgets & Pickers components."
  (:require [cljs-components.style.core :as style]))

(defmethod style/resolve-skin [:unstyled :accordion]
  [_ _ _]
  {:root "" :item "" :heading "" :trigger ""
   :indicator "" :panel "" :panel-body ""})

(defmethod style/resolve-skin [:unstyled :breadcrumb]
  [_ _ _]
  {:root "" :list "" :item "" :link ""
   :current "" :separator "" :ellipsis ""})

(defmethod style/resolve-skin [:unstyled :avatar]
  [_ _ _]
  {:root "" :image "" :fallback "" :status ""})

(defmethod style/resolve-skin [:unstyled :slider]
  [_ _ _]
  {:root "" :label "" :value "" :track ""
   :range "" :thumb "" :marks "" :mark ""})

(defmethod style/resolve-skin [:unstyled :tag-input]
  [_ _ _]
  {:root "" :label "" :control "" :list "" :tag "" :tag-label ""
   :remove-btn "" :input "" :suggestions "" :suggestion ""
   :error "" :status ""})

(defmethod style/resolve-skin [:unstyled :toggle-group]
  [_ _ _]
  {:root "" :item ""})

(defmethod style/resolve-skin [:unstyled :inline-edit]
  [_ _ _]
  {:root "" :trigger "" :form "" :input "" :actions ""
   :save-btn "" :cancel-btn "" :error ""})

(defmethod style/resolve-skin [:unstyled :command-palette]
  [_ _ _]
  {:dialog "" :panel "" :input-wrap "" :input "" :list ""
   :group "" :group-label "" :item "" :label "" :shortcut "" :empty ""})

(defmethod style/resolve-skin [:unstyled :date-picker]
  [_ _ _]
  {:root "" :trigger "" :popover "" :header "" :month-label ""
   :nav-btn "" :grid "" :weekday "" :week "" :day ""
   :footer "" :today-btn "" :clear-btn ""})

(defmethod style/resolve-skin [:unstyled :tree-view]
  [_ _ _]
  {:root "" :group "" :item "" :toggle "" :icon "" :label ""})

(defmethod style/resolve-skin [:unstyled :stepper]
  [_ _ _]
  {:root "" :list "" :step "" :trigger "" :indicator "" :content ""
   :title "" :description "" :connector "" :actions ""
   :prev-btn "" :next-btn ""})

(defmethod style/resolve-skin [:unstyled :sheet]
  [_ _ _]
  {:dialog "" :panel "" :header "" :title "" :close-btn ""
   :description "" :body "" :footer ""})
