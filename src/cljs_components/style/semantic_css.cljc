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
  {:xs "cc-btn-xs" :sm "cc-btn-sm" :md "cc-btn-md"})

(def ^:private btn-var-cls
  {:primary "cc-btn-primary" :danger "cc-btn-danger"
   :tonal "cc-btn-tonal" :info "cc-btn-info"})

(defmethod style/resolve-skin [:semantic-css :button]
  [_ _ {:keys [variant size]}]
  {:root (style/join-classes "cc-btn"
                             (get btn-size-cls (or size :md) "cc-btn-md")
                             (get btn-var-cls variant ""))})

(defmethod style/resolve-skin [:semantic-css :help-button]
  [_ _ _]
  {:root "cc-help-btn"})

(def ^:private badge-tone-cls
  {:info "cc-badge-info" :success "cc-badge-success"
   :warning "cc-badge-warning" :danger "cc-badge-danger"})

(defmethod style/resolve-skin [:semantic-css :badge]
  [_ _ {:keys [tone]}]
  {:root (style/join-classes "cc-badge" (get badge-tone-cls tone ""))})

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
  [_ _ {:keys [tone]}]
  {:root (style/join-classes "cc-alert"
                             (get alert-tone-cls (or tone :info) ""))
   :title "cc-alert-title"
   :description "cc-alert-desc"
   :body "cc-alert-body"
   :footer "cc-alert-footer"})

(defmethod style/resolve-skin [:semantic-css :progress]
  [_ _ _]
  {:root "cc-progress"
   :header "cc-progress-header"
   :label "cc-progress-label"
   :value "cc-progress-value"
   :track "cc-progress-track"
   :fill "cc-progress-fill"})

(defmethod style/resolve-skin [:semantic-css :card]
  [_ _ _]
  {:root "cc-card"
   :heading "cc-card-heading"
   :trigger "cc-card-trigger"
   :icon "cc-card-icon"
   :body "cc-card-body"})

(defmethod style/resolve-skin [:semantic-css :table]
  [_ _ _]
  {:container "cc-table-container"
   :table "cc-table"
   :caption "cc-table-caption"
   :thead "cc-thead"
   :tbody "cc-tbody"
   :tr "cc-tr"
   :th "cc-th"
   :sort-btn "cc-sort-btn"
   :td "cc-td"})

(defmethod style/resolve-skin [:semantic-css :kv-list]
  [_ _ _]
  {:root "cc-kv"
   :title "cc-kv-title"
   :list "cc-kv-list"
   :row "cc-kv-row"
   :key "cc-kv-key"
   :value "cc-kv-val"})

(defmethod style/resolve-skin [:semantic-css :code-view]
  [_ _ _]
  {:root "cc-code-pre"
   :code ""})
