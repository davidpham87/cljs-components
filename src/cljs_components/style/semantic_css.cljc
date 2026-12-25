(ns cljs-components.style.semantic-css
  "Built-in :semantic-css skin using .cc-* classes driven by --cc-* tokens."
  (:require [cljs-components.style.core :as style]
            [cljs-components.style.semantic-css-forms-overlays]
            [cljs-components.style.semantic-css-widgets]
            [cljs-components.style.semantic-css-data-ux]))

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

(defmethod style/resolve-skin [:semantic-css :text-input]
  [_ _ state]
  {:root (if (false? (:input/valid? state))
           "cc-input cc-input-invalid"
           "cc-input")})

(defmethod style/resolve-skin [:semantic-css :text-field]
  [_ _ state]
  (let [inv? (false? (:input/valid? state))]
    {:root (if inv? "cc-field cc-field-invalid" "cc-field")
     :label "cc-field-label"
     :required "cc-field-required"
     :helper "cc-field-helper"
     :control (if inv? "cc-field-control cc-control-invalid"
                  "cc-field-control")
     :prefix "cc-field-affix"
     :input "cc-field-input"
     :clear-btn "cc-field-action"
     :toggle-btn "cc-field-action"
     :suffix "cc-field-affix"
     :footer "cc-field-footer"
     :error "cc-field-error"
     :counter "cc-field-counter"}))

(defmethod style/resolve-skin [:semantic-css :textarea]
  [_ _ state]
  {:root (if (false? (:input/valid? state))
           "cc-textarea cc-input-invalid"
           "cc-textarea")})

(defmethod style/resolve-skin [:semantic-css :code-input]
  [_ _ state]
  {:root (if (false? (:input/valid? state))
           "cc-code-box cc-input-invalid"
           "cc-code-box")
   :toolbar "cc-code-toolbar"
   :format-label "cc-code-format"
   :actions "cc-code-actions"
   :action-btn "cc-field-action"
   :editor-wrap "cc-code-wrap"
   :gutter "cc-code-gutter"
   :layer-wrap "cc-code-layer"
   :highlight "cc-code-highlight"
   :input "cc-code-overlay"
   :diagnostics "cc-code-diagnostics"
   :diag-ok "cc-code-ok"
   :diag-item "cc-code-diag"})

(def ^:private btn-size-cls
  {:xs "cc-btn-xs" :sm "cc-btn-sm" :md "cc-btn-md" :lg "cc-btn-lg"})

(def ^:private btn-var-cls
  {:primary "cc-btn-primary" :danger "cc-btn-danger"
   :tonal "cc-btn-tonal" :info "cc-btn-info"})

(defmethod style/resolve-skin [:semantic-css :button]
  [_ _ {:keys [variant size]}]
  {:root (style/join-classes "cc-btn"
                             (get btn-size-cls (or size :md) "cc-btn-md")
                             (get btn-var-cls variant ""))})

(defmethod style/resolve-skin [:semantic-css :help-button]
  [_ _ {:keys [disabled?]}]
  {:root (style/join-classes "cc-help-btn"
                             (when disabled? "cc-help-btn-disabled"))})

(def ^:private badge-size-cls
  {:xs "cc-badge-xs" :sm "cc-badge-sm" :md "cc-badge-md"})

(def ^:private badge-var-cls
  {:soft "" :solid "cc-badge-solid" :outline "cc-badge-outline"})

(def ^:private badge-tone-cls
  {:info "cc-badge-info" :success "cc-badge-success"
   :warning "cc-badge-warning" :danger "cc-badge-danger"})

(defmethod style/resolve-skin [:semantic-css :badge]
  [_ _ {:keys [tone size variant]}]
  {:root (style/join-classes "cc-badge"
                             (get badge-size-cls (or size :sm) "cc-badge-sm")
                             (get badge-var-cls (or variant :soft) "")
                             (get badge-tone-cls tone ""))})

(defmethod style/resolve-skin [:semantic-css :label]
  [_ _ _]
  {:root "cc-label"})

(defmethod style/resolve-skin [:semantic-css :select]
  [_ _ state]
  {:root "cc-field"
   :label "cc-field-label"
   :helper "cc-field-helper"
   :input (if (false? (:select/valid? state))
            "cc-select cc-input-invalid"
            "cc-select")
   :error "cc-field-error"})

(def ^:private alert-tone-cls
  {:info "cc-alert-info" :success "cc-alert-success"
   :warning "cc-alert-warning" :danger "cc-alert-danger"})

(defmethod style/resolve-skin [:semantic-css :alert]
  [_ _ {:keys [tone compact?]}]
  {:root (style/join-classes "cc-alert"
                             (when compact? "cc-alert-compact")
                             (get alert-tone-cls (or tone :info) ""))
   :title "cc-alert-title"
   :dismiss "cc-alert-dismiss"
   :description "cc-alert-desc"
   :body "cc-alert-body"
   :footer "cc-alert-footer"})

(def ^:private progress-tone-cls
  {:info "cc-progress-fill-info" :success "cc-progress-fill-success"
   :warning "cc-progress-fill-warning" :danger "cc-progress-fill-danger"})

(defmethod style/resolve-skin [:semantic-css :progress]
  [_ _ {:keys [tone indeterminate?]}]
  {:root "cc-progress"
   :header "cc-progress-header"
   :label "cc-progress-label"
   :value "cc-progress-value"
   :track "cc-progress-track"
   :fill (style/join-classes
          "cc-progress-fill"
          (when indeterminate? "cc-progress-fill-indeterminate")
          (get progress-tone-cls tone ""))})

(defmethod style/resolve-skin [:semantic-css :card]
  [_ _ _]
  {:root "cc-card"
   :heading "cc-card-heading"
   :trigger "cc-card-trigger"
   :icon "cc-card-icon"
   :body "cc-card-body"})

(defmethod style/resolve-skin [:semantic-css :table]
  [_ _ _]
  {:root "cc-table-root"
   :container "cc-table-container"
   :table "cc-table"
   :caption "cc-table-caption"
   :thead "cc-thead"
   :tbody "cc-tbody"
   :tr "cc-tr"
   :th "cc-th"
   :sort-btn "cc-sort-btn"
   :sort-icon "cc-sort-icon"
   :td "cc-td"
   :empty "cc-table-empty"})

(defmethod style/resolve-skin [:semantic-css :kv-list]
  [_ _ _]
  {:root "cc-kv"
   :title "cc-kv-title"
   :list "cc-kv-list"
   :row "cc-kv-row"
   :key "cc-kv-key"
   :value "cc-kv-val"
   :empty "cc-kv-empty"})

(defmethod style/resolve-skin [:semantic-css :code-view]
  [_ _ _]
  {:root "cc-code-pre"
   :code ""})

(defmethod style/resolve-skin [:semantic-css :layout]
  [_ _ _]
  {:root "cc-main" :page "cc-page" :container "cc-container"
   :section "cc-section" :grid "cc-grid" :flex-row "cc-flex-row"
   :flex-col "cc-flex-col" :header "cc-header" :main "cc-main"})

(defmethod style/resolve-skin [:semantic-css :page-header]
  [_ _ _]
  {:root "cc-page-header" :title "cc-page-title"
   :subtitle "cc-page-subtitle" :actions "cc-page-actions"})

(defmethod style/resolve-skin [:semantic-css :section-header]
  [_ _ _]
  {:root "cc-section-header" :title "cc-section-title"
   :description "cc-section-desc" :actions "cc-page-actions"})

(defmethod style/resolve-skin [:semantic-css :tool-view]
  [_ _ _]
  {:root "cc-tool-view" :toolbar "cc-tool-toolbar"
   :title "cc-section-title" :actions "cc-page-actions"
   :body "cc-tool-body"})

(defmethod style/resolve-skin [:semantic-css :split-view]
  [_ _ _]
  {:root "cc-split" :mobile-bar "cc-split-mobile-bar"
   :mobile-tab "cc-split-tab" :desktop-bar "cc-split-desktop-bar"
   :mode-group "cc-split-mode-group" :mode-btn "cc-split-mode-btn"
   :panes "cc-split-panes" :pane "cc-split-pane"
   :handle "cc-split-handle"})

(defmethod style/resolve-skin [:semantic-css :tabs]
  [_ _ _]
  {:root "cc-tabs" :tablist "cc-tablist" :tab-wrap "cc-tab-wrap"
   :tab "cc-tab" :close-btn "cc-tab-close-btn" :add-btn "cc-tab-add-btn"
   :panel "cc-tab-panel" :panel-body "cc-tab-panel-body"})

(defmethod style/resolve-skin [:semantic-css :nav-tabs]
  [_ _ _]
  {:root "cc-nav-tabs" :list "cc-nav-tabs-list" :item ""
   :link "cc-nav-tab-link" :label "cc-nav-label" :badge "cc-nav-badge"})

(defmethod style/resolve-skin [:semantic-css :sidebar]
  [_ _ _]
  {:root "cc-sidebar" :list "cc-sidebar-list" :item ""
   :link "cc-sidebar-item" :icon "cc-nav-icon" :label "cc-nav-label"
   :badge "cc-sidebar-badge" :meta ""})

(defmethod style/resolve-skin [:semantic-css :top-bar]
  [_ _ _]
  {:root "cc-topbar" :menu-btn "cc-icon-btn" :brand "cc-topbar-brand"
   :nav "cc-topbar-nav" :list "cc-topbar-list" :link "cc-topbar-link"
   :icon "cc-nav-icon" :label "cc-nav-label" :badge "cc-nav-badge"
   :actions "cc-topbar-actions"})

(defmethod style/resolve-skin [:semantic-css :nav-drawer]
  [_ _ _]
  {:dialog "cc-drawer" :panel "cc-drawer-panel"
   :header "cc-drawer-header" :brand "cc-topbar-brand"
   :close-btn "cc-icon-btn" :nav "cc-drawer-nav"
   :list "cc-sidebar-list" :item "cc-drawer-item"
   :toggle "cc-drawer-toggle" :group "cc-drawer-group"
   :link "cc-sidebar-item" :icon "cc-nav-icon"
   :label "cc-nav-label" :badge "cc-nav-badge"
   :footer "cc-drawer-footer"})

(defmethod style/resolve-skin [:semantic-css :dialog]
  [_ _ _]
  {:dialog "cc-dialog" :header "cc-dialog-header"
   :title "cc-dialog-title" :close-btn "cc-icon-btn"
   :description "cc-dialog-desc" :body "cc-dialog-body"
   :footer "cc-dialog-footer"})

(defmethod style/resolve-skin [:semantic-css :controls]
  [_ _ _]
  {:root "cc-controls" :row "cc-control-row" :label "cc-control-label"
   :helper "cc-control-helper" :value "cc-control-value" :range "cc-range"
   :toggle-row "cc-toggle-row" :switch "cc-switch"
   :choice-group "cc-choice-group" :choice-btn "cc-choice-btn"
   :reset-btn "cc-btn cc-btn-sm"})

(defmethod style/resolve-skin [:semantic-css :edn-inspector]
  [_ _ _]
  {:root "cc-inspector" :header "cc-inspector-header"
   :title "cc-inspector-title" :meta "cc-inspector-meta" :pre ""})

(defmethod style/resolve-skin [:semantic-css :overlay]
  [_ _ _]
  {:root "cc-overlay-root" :mini-bar "cc-overlay-mini"
   :toolbar "cc-overlay-toolbar" :btn "cc-overlay-btn"
   :drawer "cc-overlay-drawer" :drawer-header "cc-overlay-drawer-header"
   :title "cc-overlay-title" :nav-group "cc-choice-group"})

(defmethod style/resolve-skin [:semantic-css :icon]
  [_ _ _]
  {:icon "cc-icon"})
