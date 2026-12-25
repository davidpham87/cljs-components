(ns cljs-components.style.unstyled
  "Built-in :unstyled skin emitting empty classes with semantic data hooks."
  (:require [cljs-components.style.core :as style]
            [cljs-components.style.unstyled-forms-overlays]
            [cljs-components.style.unstyled-widgets]
            [cljs-components.style.unstyled-data-ux]))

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
  {:root "" :title "" :dismiss "" :description "" :body "" :footer ""})

(defmethod style/resolve-skin [:unstyled :progress]
  [_ _ _]
  {:root "" :header "" :label "" :value "" :track "" :fill ""})

(defmethod style/resolve-skin [:unstyled :card]
  [_ _ _]
  {:root "" :heading "" :trigger "" :icon "" :body ""})

(defmethod style/resolve-skin [:unstyled :table]
  [_ _ _]
  {:root "" :container "" :table "" :caption "" :thead "" :tbody ""
   :tr "" :th "" :sort-btn "" :sort-icon "" :td "" :empty ""})

(defmethod style/resolve-skin [:unstyled :kv-list]
  [_ _ _]
  {:root "" :title "" :list "" :row "" :key "" :value "" :empty ""})

(defmethod style/resolve-skin [:unstyled :code-view]
  [_ _ _]
  {:root "" :code ""})

(defmethod style/resolve-skin [:unstyled :layout]
  [_ _ _]
  {:root "" :page "" :container "" :section "" :grid ""
   :flex-row "" :flex-col "" :header "" :main ""})

(defmethod style/resolve-skin [:unstyled :page-header]
  [_ _ _]
  {:root "" :title "" :subtitle "" :actions ""})

(defmethod style/resolve-skin [:unstyled :section-header]
  [_ _ _]
  {:root "" :title "" :description "" :actions ""})

(defmethod style/resolve-skin [:unstyled :tool-view]
  [_ _ _]
  {:root "" :toolbar "" :title "" :actions "" :body ""})

(defmethod style/resolve-skin [:unstyled :split-view]
  [_ _ _]
  {:root "" :mobile-bar "" :mobile-tab "" :desktop-bar ""
   :mode-group "" :mode-btn "" :panes "" :pane "" :handle ""})

(defmethod style/resolve-skin [:unstyled :tabs]
  [_ _ _]
  {:root "" :tablist "" :tab-wrap "" :tab "" :close-btn ""
   :add-btn "" :panel "" :panel-body ""})

(defmethod style/resolve-skin [:unstyled :nav-tabs]
  [_ _ _]
  {:root "" :list "" :item "" :link "" :label "" :badge ""})

(defmethod style/resolve-skin [:unstyled :sidebar]
  [_ _ _]
  {:root "" :list "" :item "" :link "" :icon ""
   :label "" :badge "" :meta ""})

(defmethod style/resolve-skin [:unstyled :top-bar]
  [_ _ _]
  {:root "" :menu-btn "" :brand "" :nav "" :list ""
   :link "" :icon "" :label "" :badge "" :actions ""})

(defmethod style/resolve-skin [:unstyled :nav-drawer]
  [_ _ _]
  {:dialog "" :panel "" :header "" :brand "" :close-btn ""
   :nav "" :list "" :item "" :toggle "" :group ""
   :link "" :icon "" :label "" :badge "" :footer ""})

(defmethod style/resolve-skin [:unstyled :dialog]
  [_ _ _]
  {:dialog "" :header "" :title "" :close-btn ""
   :description "" :body "" :footer ""})

(defmethod style/resolve-skin [:unstyled :controls]
  [_ _ _]
  {:root "" :row "" :label "" :helper "" :value "" :range ""
   :toggle-row "" :switch "" :choice-group "" :choice-btn ""
   :reset-btn ""})

(defmethod style/resolve-skin [:unstyled :edn-inspector]
  [_ _ _]
  {:root "" :header "" :title "" :meta "" :pre ""})

(defmethod style/resolve-skin [:unstyled :overlay]
  [_ _ _]
  {:root "" :mini-bar "" :toolbar "" :btn "" :drawer ""
   :drawer-header "" :title "" :nav-group ""})

(defmethod style/resolve-skin [:unstyled :icon]
  [_ _ _]
  {:icon ""})
