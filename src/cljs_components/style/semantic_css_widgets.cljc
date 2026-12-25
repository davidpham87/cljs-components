(ns cljs-components.style.semantic-css-widgets
  "Built-in :semantic-css skins for Widgets & Pickers components."
  (:require [cljs-components.style.core :as style]))

(defmethod style/resolve-skin [:semantic-css :accordion]
  [_ _ _]
  {:root "cc-accordion"
   :item "cc-accordion-item"
   :heading "cc-accordion-heading"
   :trigger "cc-accordion-trigger"
   :indicator "cc-accordion-indicator"
   :panel "cc-accordion-panel"
   :panel-body "cc-accordion-body"})

(defmethod style/resolve-skin [:semantic-css :breadcrumb]
  [_ _ _]
  {:root "cc-breadcrumb"
   :list "cc-breadcrumb-list"
   :item "cc-breadcrumb-item"
   :link "cc-breadcrumb-link"
   :current "cc-breadcrumb-current"
   :separator "cc-breadcrumb-sep"
   :ellipsis "cc-breadcrumb-ellipsis"})

(def ^:private avatar-sizes
  {:xs "cc-avatar-xs" :sm "cc-avatar-sm"
   :md "cc-avatar-md" :lg "cc-avatar-lg"})

(def ^:private avatar-status
  {:online "cc-avatar-status-online" :offline "cc-avatar-status-offline"
   :busy "cc-avatar-status-busy" :away "cc-avatar-status-away"})

(defmethod style/resolve-skin [:semantic-css :avatar]
  [_ _ {:avatar/keys [size shape status]}]
  {:root (style/join-classes
          "cc-avatar"
          (get avatar-sizes (or size :md) "cc-avatar-md")
          (when (= :square shape) "cc-avatar-square"))
   :image "cc-avatar-img"
   :fallback "cc-avatar-fallback"
   :status (style/join-classes
            "cc-avatar-status"
            (get avatar-status status "cc-avatar-status-offline"))})

(defmethod style/resolve-skin [:semantic-css :slider]
  [_ _ _]
  {:root "cc-slider"
   :label "cc-slider-label"
   :value "cc-slider-value"
   :track "cc-slider-track"
   :range "cc-slider-range"
   :thumb "cc-slider-thumb"
   :marks "cc-slider-marks"
   :mark "cc-slider-mark"})

(defmethod style/resolve-skin [:semantic-css :tag-input]
  [_ _ _]
  {:root "cc-tag-input"
   :label "cc-field-label"
   :control "cc-tag-control"
   :list "cc-tag-list"
   :tag "cc-tag-chip"
   :tag-label "cc-tag-label"
   :remove-btn "cc-tag-remove"
   :input "cc-tag-field"
   :suggestions "cc-tag-suggestions"
   :suggestion "cc-tag-suggestion"
   :error "cc-field-error"
   :status "cc-sr-only"})

(defmethod style/resolve-skin [:semantic-css :toggle-group]
  [_ _ _]
  {:root "cc-toggle-group"
   :item "cc-toggle-group-item"})

(defmethod style/resolve-skin [:semantic-css :inline-edit]
  [_ _ _]
  {:root "cc-inline-edit"
   :trigger "cc-inline-edit-trigger"
   :form "cc-inline-edit-form"
   :input "cc-inline-edit-input"
   :actions "cc-inline-edit-actions"
   :save-btn "cc-btn cc-btn-xs cc-btn-primary"
   :cancel-btn "cc-btn cc-btn-xs"
   :error "cc-field-error"})

(defmethod style/resolve-skin [:semantic-css :command-palette]
  [_ _ _]
  {:dialog "cc-cmd-dialog"
   :panel "cc-cmd-panel"
   :input-wrap "cc-cmd-input-wrap"
   :input "cc-cmd-input"
   :list "cc-cmd-list"
   :group "cc-cmd-group"
   :group-label "cc-cmd-group-label"
   :item "cc-cmd-item"
   :label "cc-cmd-label"
   :shortcut "cc-cmd-shortcut"
   :empty "cc-cmd-empty"})

(defmethod style/resolve-skin [:semantic-css :date-picker]
  [_ _ _]
  {:root "cc-dp"
   :trigger "cc-dp-trigger"
   :popover "cc-dp-popover"
   :header "cc-dp-header"
   :month-label "cc-dp-month"
   :nav-btn "cc-dp-nav-btn"
   :grid "cc-dp-grid"
   :weekday "cc-dp-weekday"
   :week "cc-dp-week"
   :day "cc-dp-day"
   :footer "cc-dp-footer"
   :today-btn "cc-dp-today"
   :clear-btn "cc-dp-clear"})

(defmethod style/resolve-skin [:semantic-css :tree-view]
  [_ _ _]
  {:root "cc-tree"
   :group "cc-tree-group"
   :item "cc-tree-item"
   :toggle "cc-tree-toggle"
   :icon "cc-tree-icon"
   :label "cc-tree-label"})

(defmethod style/resolve-skin [:semantic-css :stepper]
  [_ _ _]
  {:root "cc-stepper"
   :list "cc-stepper-list"
   :step "cc-stepper-step"
   :trigger "cc-stepper-trigger"
   :indicator "cc-stepper-indicator"
   :content "cc-stepper-content"
   :title "cc-stepper-title"
   :description "cc-stepper-desc"
   :connector "cc-stepper-connector"
   :actions "cc-stepper-actions"
   :prev-btn "cc-btn cc-btn-sm"
   :next-btn "cc-btn cc-btn-sm cc-btn-primary"})

(defmethod style/resolve-skin [:semantic-css :sheet]
  [_ _ _]
  {:dialog "cc-sheet"
   :panel "cc-sheet-panel"
   :header "cc-sheet-header"
   :title "cc-sheet-title"
   :close-btn "cc-icon-btn"
   :description "cc-sheet-desc"
   :body "cc-sheet-body"
   :footer "cc-sheet-footer"})
