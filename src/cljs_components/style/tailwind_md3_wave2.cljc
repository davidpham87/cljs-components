(ns cljs-components.style.tailwind-md3-wave2
  "Static Tailwind v4 literal slot definitions for Wave 2 primitives."
  (:require [cljs-components.style.core :as style]))

;; Tailwind v4 Oxide requires complete static utility string literals.
(def ^:private btn-base
  (str "inline-flex items-center justify-center gap-1.5 rounded-full border "
       "font-medium transition-colors cursor-pointer "
       "disabled:opacity-55 disabled:cursor-not-allowed "
       "focus-visible:outline-2 focus-visible:outline-offset-2 "
       "focus-visible:outline-[var(--cc-focus-ring)]"))

(def ^:private btn-sizes
  {:xs "px-3 py-1 text-xs"
   :sm "px-4 py-1.5 text-sm"
   :md "px-5 py-2 text-sm font-semibold"})

(def ^:private btn-variants
  {:default (str "border-[var(--cc-border)] bg-[var(--cc-surface)] "
                 "text-[var(--cc-text-primary)] "
                 "hover:bg-[var(--cc-state-hover)]")
   :primary (str "border-[var(--cc-primary)] bg-[var(--cc-primary)] "
                 "text-[var(--cc-on-primary)] hover:opacity-90")
   :danger (str "border-[var(--cc-danger)] bg-[var(--cc-danger)] "
                "text-white hover:opacity-90")
   :tonal (str "border-[var(--cc-border-subtle)] "
               "bg-[var(--cc-surface-high)] text-[var(--cc-text-primary)] "
               "hover:bg-[var(--cc-state-hover)]")
   :info (str "border-[var(--cc-info)] bg-[var(--cc-info)] "
              "text-white hover:opacity-90")})

(defmethod style/resolve-skin [:tailwind-md3 :button]
  [_ _ {:keys [variant size]}]
  {:root (style/join-classes
          btn-base
          (get btn-sizes (or size :md) (:md btn-sizes))
          (get btn-variants (or variant :default) (:default btn-variants)))})

(defmethod style/resolve-skin [:tailwind-md3 :help-button]
  [_ _ _]
  {:root (str "inline-flex h-7 w-7 items-center justify-center rounded-full "
              "border border-[var(--cc-border-subtle)] text-xs font-bold "
              "text-[var(--cc-text-secondary)] hover:opacity-100 "
              "opacity-80 hover:bg-[var(--cc-state-hover)]")})

(def ^:private badge-tones
  {:default (str "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)] "
                 "text-[var(--cc-text-secondary)]")
   :info (str "border-[var(--cc-info)] bg-[var(--cc-info-bg)] "
              "text-[var(--cc-info)]")
   :success (str "border-[var(--cc-success)] bg-[var(--cc-success-bg)] "
                 "text-[var(--cc-success)]")
   :warning (str "border-[var(--cc-warning)] bg-[var(--cc-warning-bg)] "
                 "text-[var(--cc-warning)]")
   :danger (str "border-[var(--cc-danger)] bg-[var(--cc-error-bg)] "
                "text-[var(--cc-danger)]")})

(defmethod style/resolve-skin [:tailwind-md3 :badge]
  [_ _ {:keys [tone]}]
  {:root (style/join-classes
          (str "inline-flex items-center rounded-full border "
               "px-2.5 py-0.5 text-xs font-medium")
          (get badge-tones (or tone :default) (:default badge-tones)))})

(defmethod style/resolve-skin [:tailwind-md3 :label]
  [_ _ _]
  {:root (str "block text-xs font-semibold uppercase tracking-wide mb-1.5 "
              "text-[var(--cc-text-secondary)]")})

(defmethod style/resolve-skin [:tailwind-md3 :select]
  [_ _ state]
  {:root "flex flex-col gap-1.5 w-full"
   :label "text-xs font-semibold tracking-wide text-[var(--cc-text-primary)]"
   :helper "text-xs text-[var(--cc-text-secondary)]"
   :input (if (false? (:select/valid? state))
            (str "w-full rounded-xl border px-3 py-2 text-sm "
                 "bg-[var(--cc-input-bg)] text-[var(--cc-text-primary)] "
                 "border-[var(--cc-danger)]")
            (str "w-full rounded-xl border px-3 py-2 text-sm cursor-pointer "
                 "bg-[var(--cc-input-bg)] text-[var(--cc-text-primary)] "
                 "border-[var(--cc-border)] focus:border-[var(--cc-primary)]"))
   :error "text-xs font-medium text-[var(--cc-danger)]"})

(def ^:private alert-tones
  {:info "border-[var(--cc-info)] bg-[var(--cc-info-bg)]"
   :success "border-[var(--cc-success)] bg-[var(--cc-success-bg)]"
   :warning "border-[var(--cc-warning)] bg-[var(--cc-warning-bg)]"
   :danger "border-[var(--cc-danger)] bg-[var(--cc-error-bg)]"})

(defmethod style/resolve-skin [:tailwind-md3 :alert]
  [_ _ {:keys [tone]}]
  {:root (style/join-classes
          "rounded-2xl border p-4 text-[var(--cc-text-primary)]"
          (get alert-tones (or tone :info) (:info alert-tones)))
   :title "mb-1 text-sm font-semibold"
   :description "text-sm text-[var(--cc-text-secondary)]"
   :body "text-sm"
   :footer (str "mt-3 border-t border-[var(--cc-border-subtle)] pt-2 "
                "text-xs text-[var(--cc-text-secondary)]")})

(defmethod style/resolve-skin [:tailwind-md3 :progress]
  [_ _ _]
  {:root "flex w-full flex-col gap-1.5"
   :header (str "flex items-center justify-between text-xs font-medium "
                "text-[var(--cc-text-primary)]")
   :label "truncate"
   :value "font-mono text-[var(--cc-text-secondary)]"
   :track (str "h-2 w-full overflow-hidden rounded-full "
               "bg-[var(--cc-border-subtle)]")
   :fill "h-full rounded-full bg-[var(--cc-primary)] transition-all"})

(defmethod style/resolve-skin [:tailwind-md3 :card]
  [_ _ _]
  {:root (str "overflow-hidden rounded-2xl border "
              "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)] "
              "text-[var(--cc-text-primary)]")
   :heading "m-0"
   :trigger (str "flex w-full items-center justify-between px-4 py-3 "
                 "text-left text-sm font-semibold cursor-pointer "
                 "text-[var(--cc-text-accent)] "
                 "hover:bg-[var(--cc-state-hover)]")
   :icon "text-xs shrink-0"
   :body "border-t border-[var(--cc-border-subtle)] p-4 text-sm"})

(def ^:private tw-table-slots
  {:container (str "overflow-x-auto rounded-2xl border "
                   "border-[var(--cc-border-subtle)] bg-[var(--cc-bg-page)]")
   :table (str "min-w-full border-collapse text-sm "
               "divide-y divide-[var(--cc-border-subtle)]")
   :caption (str "px-4 py-2.5 text-left text-xs font-semibold "
                 "text-[var(--cc-text-secondary)]")
   :thead "bg-[var(--cc-surface)]"
   :tbody "divide-y divide-[var(--cc-border-subtle)]"
   :tr "transition-colors hover:bg-[var(--cc-state-hover)]"
   :th (str "px-4 py-2.5 text-left text-xs font-semibold uppercase "
            "tracking-wider text-[var(--cc-text-accent)]")
   :sort-btn (str "cc-sort-btn flex w-full items-center gap-1.5 px-4 py-2.5 "
                  "text-left text-xs font-semibold uppercase tracking-wider "
                  "cursor-pointer")
   :td "px-4 py-2 whitespace-nowrap text-sm text-[var(--cc-text-primary)]"})

(defmethod style/resolve-skin [:tailwind-md3 :table]
  [_ _ _]
  tw-table-slots)

(defmethod style/resolve-skin [:tailwind-md3 :kv-list]
  [_ _ _]
  {:root (str "rounded-2xl border border-[var(--cc-border-subtle)] "
              "bg-[var(--cc-surface)] p-4")
   :title (str "mb-3 text-xs font-bold uppercase tracking-wider "
               "text-[var(--cc-text-secondary)]")
   :list "m-0 flex flex-col gap-2"
   :row (str "flex items-baseline justify-between gap-4 border-b "
             "border-[var(--cc-border-subtle)] pb-1 text-xs")
   :key "font-semibold text-[var(--cc-text-secondary)]"
   :value "m-0 font-medium text-[var(--cc-text-primary)]"})

(defmethod style/resolve-skin [:tailwind-md3 :code-view]
  [_ _ _]
  {:root (str "w-full overflow-auto rounded-2xl border "
              "border-[var(--cc-border-subtle)] bg-[var(--cc-input-bg)] "
              "p-4 font-mono text-xs leading-6 text-[var(--cc-text-primary)]")
   :code ""})
