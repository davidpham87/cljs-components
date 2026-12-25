(ns cljs-components.style.semantic-css-data-ux
  "Built-in :semantic-css skins for Data & UX components."
  (:require [cljs-components.style.core :as style]))

(defmethod style/resolve-skin [:semantic-css :virtual-list]
  [_ _ _]
  {:root "cc-vlist"
   :inner "cc-vlist-inner"
   :spacer-top "cc-vlist-spacer"
   :spacer-bottom "cc-vlist-spacer"
   :row "cc-vlist-row"
   :empty "cc-vlist-empty"})

(defmethod style/resolve-skin [:semantic-css :diff-viewer]
  [_ _ _]
  {:root "cc-diff"
   :header "cc-diff-header"
   :title "cc-diff-title"
   :summary "cc-diff-summary"
   :added-badge "cc-diff-badge cc-diff-added"
   :removed-badge "cc-diff-badge cc-diff-removed"
   :body "cc-diff-body"
   :table "cc-diff-table"
   :row "cc-diff-row"
   :line-num "cc-diff-num"
   :marker "cc-diff-marker"
   :code "cc-diff-code"
   :cell "cc-diff-cell"})

(defmethod style/resolve-skin [:semantic-css :markdown-view]
  [_ _ _]
  {:root "cc-md"
   :heading "cc-md-heading"
   :paragraph "cc-md-p"
   :code-inline "cc-md-code"
   :code-block "cc-md-code-block"
   :blockquote "cc-md-quote"
   :list "cc-md-list"
   :list-item "cc-md-li"
   :link "cc-md-link"
   :hr "cc-md-hr"
   :table "cc-md-table"
   :th "cc-md-th"
   :td "cc-md-td"})

(defmethod style/resolve-skin [:semantic-css :stat-kpi]
  [_ _ _]
  {:root "cc-kpi"
   :header "cc-kpi-header"
   :label "cc-kpi-label"
   :icon "cc-kpi-icon"
   :value "cc-kpi-value"
   :footer "cc-kpi-footer"
   :delta "cc-kpi-delta"
   :hint "cc-kpi-hint"})

(defmethod style/resolve-skin [:semantic-css :chart-shell]
  [_ _ _]
  {:root "cc-chart"
   :header "cc-chart-header"
   :caption "cc-chart-caption"
   :title "cc-chart-title"
   :description "cc-chart-desc"
   :toggle-btn "cc-btn cc-btn-xs"
   :canvas "cc-chart-canvas"
   :table-wrap "cc-chart-table-wrap"
   :table "cc-chart-table"
   :th "cc-chart-th"
   :td "cc-chart-td"})

(defmethod style/resolve-skin [:semantic-css :context-menu]
  [_ _ _]
  {:root "cc-ctx"
   :target "cc-ctx-target"
   :menu "cc-ctx-menu"
   :item "cc-menu-item"
   :separator "cc-menu-sep"
   :label "cc-menu-label"
   :shortcut "cc-menu-shortcut"})

(defmethod style/resolve-skin [:semantic-css :toolbar]
  [_ _ _]
  {:root "cc-toolbar"
   :item "cc-toolbar-item"
   :separator "cc-toolbar-sep"})

(defmethod style/resolve-skin [:semantic-css :scroll-area]
  [_ _ _]
  {:root "cc-scroll"
   :viewport "cc-scroll-viewport"
   :content "cc-scroll-content"
   :shadow-top "cc-scroll-shadow cc-scroll-shadow-top"
   :shadow-bottom "cc-scroll-shadow cc-scroll-shadow-bottom"
   :shadow-start "cc-scroll-shadow cc-scroll-shadow-start"
   :shadow-end "cc-scroll-shadow cc-scroll-shadow-end"})

(defmethod style/resolve-skin [:semantic-css :form-controller]
  [_ _ _]
  {:root "cc-form"
   :summary "cc-form-summary"
   :summary-title "cc-form-summary-title"
   :summary-list "cc-form-summary-list"
   :summary-item "cc-form-summary-item"
   :body "cc-form-body"})
