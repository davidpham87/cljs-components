(ns cljs-components.style.semantic-css-forms-overlays
  "Built-in :semantic-css skins for utility, form, and overlay components."
  (:require [cljs-components.style.core :as style]))

;; Utility gem components

(def ^:private sem-btn-sizes
  {:xs "cc-btn-xs" :sm "cc-btn-sm" :md "cc-btn-md" :lg "cc-btn-lg"})

(def ^:private sem-icon-sizes
  {:xs "cc-icon-btn-xs" :sm "cc-icon-btn-sm"
   :md "cc-icon-btn-md" :lg "cc-icon-btn-lg"})

(def ^:private sem-btn-vars
  {:primary "cc-btn-primary" :danger "cc-btn-danger"
   :tonal "cc-btn-tonal" :info "cc-btn-info"})

(defmethod style/resolve-skin [:semantic-css :icon-button]
  [_ _ {:keys [variant size]}]
  {:root (style/join-classes
          "cc-icon-btn"
          (get sem-icon-sizes (or size :md) "cc-icon-btn-md")
          (get sem-btn-vars variant ""))})

(defmethod style/resolve-skin [:semantic-css :copy-button]
  [_ _ {:keys [variant size status]}]
  {:root (style/join-classes
          "cc-btn cc-copy-btn"
          (get sem-btn-sizes (or size :xs) "cc-btn-xs")
          (case status
            :copied "cc-copy-btn-copied"
            :error "cc-copy-btn-error"
            (get sem-btn-vars (or variant :tonal) "cc-btn-tonal")))})

(def ^:private spinner-sizes
  {:sm "cc-spinner-sm" :md "cc-spinner-md" :lg "cc-spinner-lg"})

(def ^:private spinner-tones
  {:primary "cc-spinner-primary" :info "cc-spinner-info"
   :success "cc-spinner-success" :warning "cc-spinner-warning"
   :danger "cc-spinner-danger"})

(defmethod style/resolve-skin [:semantic-css :spinner]
  [_ _ {:keys [size tone show-label?]}]
  {:root "cc-spinner"
   :ring (style/join-classes
          "cc-spinner-ring"
          (get spinner-sizes (or size :md) "cc-spinner-md")
          (get spinner-tones tone "cc-spinner-primary"))
   :label (if show-label? "cc-spinner-label" "cc-sr-only")})

(defmethod style/resolve-skin [:semantic-css :skeleton]
  [_ _ {:keys [variant]}]
  {:root (case variant
           :circle "cc-skeleton cc-skeleton-circle"
           :rect "cc-skeleton cc-skeleton-rect"
           "cc-skeleton")
   :line "cc-skeleton-line"})

(defmethod style/resolve-skin [:semantic-css :empty-state]
  [_ _ _]
  {:root "cc-empty-state"
   :icon "cc-empty-icon"
   :title "cc-empty-title"
   :description "cc-empty-desc"
   :actions "cc-empty-actions"})

(defmethod style/resolve-skin [:semantic-css :divider]
  [_ _ {:keys [orientation]}]
  {:root (if (= :vertical orientation)
           "cc-divider cc-divider-vertical"
           "cc-divider")})

(defmethod style/resolve-skin [:semantic-css :skip-link]
  [_ _ _]
  {:root "cc-skip-link"})

(defmethod style/resolve-skin [:semantic-css :disclosure]
  [_ _ _]
  {:root "cc-disclosure"
   :trigger "cc-disclosure-trigger"
   :icon "cc-disclosure-icon"
   :panel "cc-disclosure-panel"})

(defmethod style/resolve-skin [:semantic-css :theme-switcher]
  [_ _ _]
  {:root "cc-theme-switcher"
   :group "cc-theme-group"
   :pill "cc-theme-pill"
   :select "cc-theme-select"})

;; Forms & Overlays components

(defmethod style/resolve-skin [:semantic-css :checkbox]
  [_ _ _]
  {:root "cc-checkbox"
   :control "cc-checkbox-control"
   :input "cc-checkbox-input"
   :indicator "cc-checkbox-indicator"
   :label "cc-checkbox-label"
   :description "cc-checkbox-desc"
   :helper "cc-field-helper"
   :error "cc-field-error"})

(defmethod style/resolve-skin [:semantic-css :checkbox-group]
  [_ _ _]
  {:root "cc-checkbox-group"
   :legend "cc-checkbox-legend"
   :items "cc-checkbox-items"
   :helper "cc-field-helper"
   :error "cc-field-error"})

(defmethod style/resolve-skin [:semantic-css :radio-group]
  [_ _ _]
  {:root "cc-radio-group"
   :legend "cc-radio-legend"
   :items "cc-radio-items"
   :option "cc-radio-option"
   :input "cc-radio-input"
   :indicator "cc-radio-indicator"
   :label "cc-radio-label"
   :description "cc-radio-desc"
   :helper "cc-field-helper"
   :error "cc-field-error"})

(defmethod style/resolve-skin [:semantic-css :switch]
  [_ _ _]
  {:root "cc-switch-root"
   :control "cc-switch-control"
   :thumb "cc-switch-thumb"
   :label "cc-switch-label"
   :description "cc-switch-desc"})

(defmethod style/resolve-skin [:semantic-css :pagination]
  [_ _ _]
  {:root "cc-pagination"
   :list "cc-pagination-list"
   :item "cc-pagination-item"
   :prev-btn "cc-pagination-btn"
   :next-btn "cc-pagination-btn"
   :page-btn "cc-pagination-btn"
   :ellipsis "cc-pagination-ellipsis"
   :summary "cc-pagination-summary"})

(defmethod style/resolve-skin [:semantic-css :file-upload]
  [_ _ _]
  {:root "cc-upload"
   :dropzone "cc-upload-dropzone"
   :trigger "cc-btn cc-btn-sm cc-btn-primary"
   :input "cc-sr-only"
   :hint "cc-upload-hint"
   :list "cc-upload-list"
   :item "cc-upload-item"
   :item-name "cc-upload-name"
   :item-size "cc-upload-size"
   :remove-btn "cc-upload-remove"
   :error "cc-field-error"})

(defmethod style/resolve-skin [:semantic-css :popover]
  [_ _ _]
  {:root "cc-popover"
   :trigger "cc-btn cc-btn-sm"
   :content "cc-popover-content"
   :close-btn "cc-popover-close"})

(defmethod style/resolve-skin [:semantic-css :dropdown-menu]
  [_ _ _]
  {:root "cc-menu-root"
   :trigger "cc-btn cc-btn-sm"
   :menu "cc-menu"
   :item "cc-menu-item"
   :separator "cc-menu-sep"
   :label "cc-menu-label"
   :shortcut "cc-menu-shortcut"})

(defmethod style/resolve-skin [:semantic-css :tooltip]
  [_ _ _]
  {:root "cc-tooltip"
   :trigger "cc-tooltip-trigger"
   :content "cc-tooltip-content"})

(defmethod style/resolve-skin [:semantic-css :toast-viewport]
  [_ _ _]
  {:root "cc-toast-viewport"})

(def ^:private toast-tone-cls
  {:info "cc-toast-info" :success "cc-toast-success"
   :warning "cc-toast-warning" :danger "cc-toast-danger"})

(defmethod style/resolve-skin [:semantic-css :toast-item]
  [_ _ item]
  {:root (style/join-classes
          "cc-toast"
          (get toast-tone-cls (:toast/tone item) "cc-toast-info"))
   :content "cc-toast-content"
   :title "cc-toast-title"
   :description "cc-toast-desc"
   :actions "cc-toast-actions"
   :action-btn "cc-toast-action"
   :close-btn "cc-toast-close"})

(defmethod style/resolve-skin [:semantic-css :combobox]
  [_ _ _]
  {:root "cc-combobox"
   :label "cc-field-label"
   :control "cc-combobox-control"
   :input "cc-combobox-input"
   :clear-btn "cc-combobox-btn"
   :toggle-btn "cc-combobox-btn"
   :listbox "cc-combobox-listbox"
   :option "cc-combobox-option"
   :empty "cc-combobox-empty"
   :error "cc-field-error"})
