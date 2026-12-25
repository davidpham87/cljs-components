(ns cljs-components.style.unstyled-forms-overlays
  "Built-in :unstyled skins for Utility gems and Forms & Overlays components."
  (:require [cljs-components.style.core :as style]))

;; Utility gem components

(defmethod style/resolve-skin [:unstyled :icon-button] [_ _ _] {:root ""})
(defmethod style/resolve-skin [:unstyled :copy-button] [_ _ _] {:root ""})

(defmethod style/resolve-skin [:unstyled :spinner]
  [_ _ _]
  {:root "" :ring "" :label ""})

(defmethod style/resolve-skin [:unstyled :skeleton]
  [_ _ _]
  {:root "" :line ""})

(defmethod style/resolve-skin [:unstyled :empty-state]
  [_ _ _]
  {:root "" :icon "" :title "" :description "" :actions ""})

(defmethod style/resolve-skin [:unstyled :divider] [_ _ _] {:root ""})
(defmethod style/resolve-skin [:unstyled :skip-link] [_ _ _] {:root ""})

(defmethod style/resolve-skin [:unstyled :disclosure]
  [_ _ _]
  {:root "" :trigger "" :icon "" :panel ""})

(defmethod style/resolve-skin [:unstyled :theme-switcher]
  [_ _ _]
  {:root "" :group "" :pill "" :select ""})

;; Forms & Overlays components

(defmethod style/resolve-skin [:unstyled :checkbox]
  [_ _ _]
  {:root "" :control "" :input "" :indicator "" :label ""
   :description "" :helper "" :error ""})

(defmethod style/resolve-skin [:unstyled :checkbox-group]
  [_ _ _]
  {:root "" :legend "" :items "" :helper "" :error ""})

(defmethod style/resolve-skin [:unstyled :radio-group]
  [_ _ _]
  {:root "" :legend "" :items "" :option "" :input "" :indicator ""
   :label "" :description "" :helper "" :error ""})

(defmethod style/resolve-skin [:unstyled :switch]
  [_ _ _]
  {:root "" :control "" :thumb "" :label "" :description ""})

(defmethod style/resolve-skin [:unstyled :pagination]
  [_ _ _]
  {:root "" :list "" :item "" :prev-btn "" :next-btn ""
   :page-btn "" :ellipsis "" :summary ""})

(defmethod style/resolve-skin [:unstyled :file-upload]
  [_ _ _]
  {:root "" :dropzone "" :trigger "" :input "" :hint "" :list ""
   :item "" :item-name "" :item-size "" :remove-btn "" :error ""})

(defmethod style/resolve-skin [:unstyled :popover]
  [_ _ _]
  {:root "" :trigger "" :content "" :close-btn ""})

(defmethod style/resolve-skin [:unstyled :dropdown-menu]
  [_ _ _]
  {:root "" :trigger "" :menu "" :item "" :separator ""
   :label "" :shortcut ""})

(defmethod style/resolve-skin [:unstyled :tooltip]
  [_ _ _]
  {:root "" :trigger "" :content ""})

(defmethod style/resolve-skin [:unstyled :toast-viewport]
  [_ _ _]
  {:root ""})

(defmethod style/resolve-skin [:unstyled :toast-item]
  [_ _ _]
  {:root "" :content "" :title "" :description ""
   :actions "" :action-btn "" :close-btn ""})

(defmethod style/resolve-skin [:unstyled :combobox]
  [_ _ _]
  {:root "" :label "" :control "" :input "" :clear-btn ""
   :toggle-btn "" :listbox "" :option "" :empty "" :error ""})
