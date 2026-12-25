(ns cljs-components.style.unstyled-data-ux
  "Built-in :unstyled skins for Data & UX components."
  (:require [cljs-components.style.core :as style]))

(defmethod style/resolve-skin [:unstyled :virtual-list]
  [_ _ _]
  {:root "" :inner "" :spacer-top "" :spacer-bottom "" :row "" :empty ""})

(defmethod style/resolve-skin [:unstyled :diff-viewer]
  [_ _ _]
  {:root "" :header "" :title "" :summary "" :added-badge ""
   :removed-badge "" :body "" :table "" :row "" :line-num ""
   :marker "" :code "" :cell ""})

(defmethod style/resolve-skin [:unstyled :markdown-view]
  [_ _ _]
  {:root "" :heading "" :paragraph "" :code-inline "" :code-block ""
   :blockquote "" :list "" :list-item "" :link "" :hr ""
   :table "" :th "" :td ""})

(defmethod style/resolve-skin [:unstyled :stat-kpi]
  [_ _ _]
  {:root "" :header "" :label "" :icon "" :value ""
   :footer "" :delta "" :hint ""})

(defmethod style/resolve-skin [:unstyled :chart-shell]
  [_ _ _]
  {:root "" :header "" :caption "" :title "" :description ""
   :toggle-btn "" :canvas "" :table-wrap "" :table "" :th "" :td ""})

(defmethod style/resolve-skin [:unstyled :context-menu]
  [_ _ _]
  {:root "" :target "" :menu "" :item "" :separator ""
   :label "" :shortcut ""})

(defmethod style/resolve-skin [:unstyled :toolbar]
  [_ _ _]
  {:root "" :item "" :separator ""})

(defmethod style/resolve-skin [:unstyled :scroll-area]
  [_ _ _]
  {:root "" :viewport "" :content "" :shadow-top ""
   :shadow-bottom "" :shadow-start "" :shadow-end ""})

(defmethod style/resolve-skin [:unstyled :form-controller]
  [_ _ _]
  {:root "" :summary "" :summary-title "" :summary-list ""
   :summary-item "" :body ""})
