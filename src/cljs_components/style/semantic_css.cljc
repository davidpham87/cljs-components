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
