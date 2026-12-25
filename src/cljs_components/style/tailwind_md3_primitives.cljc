(ns cljs-components.style.tailwind-md3-primitives
  "Static Tailwind v4 literal slot definitions for core primitives."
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
   :md "px-5 py-2 text-sm font-semibold"
   :lg "px-6 py-2.5 text-base font-semibold"})

(def ^:private icon-btn-sizes
  {:xs "h-6 w-6 text-xs"
   :sm "h-8 w-8 text-sm"
   :md "h-9 w-9 text-sm"
   :lg "h-11 w-11 text-base"})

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

(defmethod style/resolve-skin [:tailwind-md3 :icon-button]
  [_ _ {:keys [variant size]}]
  {:root (style/join-classes
          btn-base "shrink-0 p-0"
          (get icon-btn-sizes (or size :md) (:md icon-btn-sizes))
          (get btn-variants (or variant :default) (:default btn-variants)))})

(defmethod style/resolve-skin [:tailwind-md3 :copy-button]
  [_ _ {:keys [variant size status]}]
  {:root (style/join-classes
          btn-base
          (get btn-sizes (or size :xs) (:xs btn-sizes))
          (case status
            :copied (str "border-[var(--cc-success)] "
                         "bg-[var(--cc-success-bg)] "
                         "text-[var(--cc-success)]")
            :error (str "border-[var(--cc-danger)] "
                        "bg-[var(--cc-error-bg)] "
                        "text-[var(--cc-danger)]")
            (get btn-variants (or variant :tonal) (:tonal btn-variants))))})

(defmethod style/resolve-skin [:tailwind-md3 :help-button]
  [_ _ {:keys [disabled?]}]
  {:root (style/join-classes
          "inline-flex h-7 w-7 items-center justify-center rounded-full"
          "border border-[var(--cc-border-subtle)] text-xs font-bold"
          "text-[var(--cc-text-secondary)]"
          (if disabled?
            "opacity-45 cursor-not-allowed"
            "opacity-80 hover:opacity-100 hover:bg-[var(--cc-state-hover)]"))})

(def ^:private badge-sizes
  {:xs "px-1.5 py-0 text-[10px]"
   :sm "px-2.5 py-0.5 text-xs"
   :md "px-3 py-1 text-sm"})

(def ^:private badge-soft-tones
  {:default (str "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)] "
                 "text-[var(--cc-text-secondary)]")
   :info "border-[var(--cc-info)] bg-[var(--cc-info-bg)] text-[var(--cc-info)]"
   :success (str "border-[var(--cc-success)] bg-[var(--cc-success-bg)] "
                 "text-[var(--cc-success)]")
   :warning (str "border-[var(--cc-warning)] bg-[var(--cc-warning-bg)] "
                 "text-[var(--cc-warning)]")
   :danger (str "border-[var(--cc-danger)] bg-[var(--cc-error-bg)] "
                "text-[var(--cc-danger)]")})

(def ^:private badge-solid-tones
  {:default (str "border-[var(--cc-text-primary)] "
                 "bg-[var(--cc-text-primary)] text-[var(--cc-bg-page)]")
   :info "border-[var(--cc-info)] bg-[var(--cc-info)] text-white"
   :success "border-[var(--cc-success)] bg-[var(--cc-success)] text-white"
   :warning "border-[var(--cc-warning)] bg-[var(--cc-warning)] text-black"
   :danger "border-[var(--cc-danger)] bg-[var(--cc-danger)] text-white"})

(def ^:private badge-outline-tones
  {:default (str "border-[var(--cc-border)] bg-transparent "
                 "text-[var(--cc-text-secondary)]")
   :info "border-[var(--cc-info)] bg-transparent text-[var(--cc-info)]"
   :success "border-[var(--cc-success)] bg-transparent text-[var(--cc-success)]"
   :warning "border-[var(--cc-warning)] bg-transparent text-[var(--cc-warning)]"
   :danger "border-[var(--cc-danger)] bg-transparent text-[var(--cc-danger)]"})

(defmethod style/resolve-skin [:tailwind-md3 :badge]
  [_ _ {:keys [tone size variant]}]
  (let [t (or tone :default)
        t-map (case variant
                :solid badge-solid-tones
                :outline badge-outline-tones
                badge-soft-tones)]
    {:root (style/join-classes
            "inline-flex items-center rounded-full border font-medium"
            (get badge-sizes (or size :sm) (:sm badge-sizes))
            (get t-map t (:default t-map)))}))

(defmethod style/resolve-skin [:tailwind-md3 :label]
  [_ _ _]
  {:root (str "block text-xs font-semibold uppercase tracking-wide mb-1.5 "
              "text-[var(--cc-text-secondary)]")})

(defmethod style/resolve-skin [:tailwind-md3 :select]
  [_ _ state]
  {:root "flex flex-col gap-1.5 w-full"
   :label "text-xs font-semibold tracking-wide text-[var(--cc-text-primary)]"
   :helper "text-xs text-[var(--cc-text-secondary)]"
   :input (style/join-classes
           "w-full rounded-xl border px-3 py-2 text-sm cursor-pointer"
           "bg-[var(--cc-input-bg)] text-[var(--cc-text-primary)]"
           "disabled:opacity-55 disabled:cursor-not-allowed"
           (if (false? (:select/valid? state))
             "border-[var(--cc-danger)]"
             "border-[var(--cc-border)] focus:border-[var(--cc-primary)]"))
   :error "text-xs font-medium text-[var(--cc-danger)]"})

(def ^:private alert-tones
  {:info "border-[var(--cc-info)] bg-[var(--cc-info-bg)]"
   :success "border-[var(--cc-success)] bg-[var(--cc-success-bg)]"
   :warning "border-[var(--cc-warning)] bg-[var(--cc-warning-bg)]"
   :danger "border-[var(--cc-danger)] bg-[var(--cc-error-bg)]"})

(defmethod style/resolve-skin [:tailwind-md3 :alert]
  [_ _ {:keys [tone compact?]}]
  {:root (style/join-classes
          "relative rounded-2xl border text-[var(--cc-text-primary)]"
          (if compact? "px-3 py-2 text-xs" "p-4")
          (get alert-tones (or tone :info) (:info alert-tones)))
   :title "mb-1 pr-6 text-sm font-semibold"
   :dismiss (str "absolute right-2 top-2 inline-flex h-6 w-6 items-center "
                 "justify-center rounded-full text-sm cursor-pointer "
                 "text-[var(--cc-text-secondary)] "
                 "hover:bg-[var(--cc-state-hover)]")
   :description "text-sm text-[var(--cc-text-secondary)]"
   :body "text-sm"
   :footer (str "mt-3 border-t border-[var(--cc-border-subtle)] pt-2 "
                "text-xs text-[var(--cc-text-secondary)]")})

(def ^:private progress-tones
  {:default "bg-[var(--cc-primary)]"
   :info "bg-[var(--cc-info)]"
   :success "bg-[var(--cc-success)]"
   :warning "bg-[var(--cc-warning)]"
   :danger "bg-[var(--cc-danger)]"})

(defmethod style/resolve-skin [:tailwind-md3 :progress]
  [_ _ {:keys [tone indeterminate?]}]
  {:root "flex w-full flex-col gap-1.5"
   :header (str "flex items-center justify-between text-xs font-medium "
                "text-[var(--cc-text-primary)]")
   :label "truncate"
   :value "font-mono text-[var(--cc-text-secondary)]"
   :track (str "h-2 w-full overflow-hidden rounded-full "
               "bg-[var(--cc-border-subtle)]")
   :fill (style/join-classes
          "h-full rounded-full transition-all"
          (when indeterminate? "w-1/2 animate-pulse")
          (get progress-tones (or tone :default) (:default progress-tones)))})

(defmethod style/resolve-skin [:tailwind-md3 :card]
  [_ _ _]
  {:root (str "overflow-hidden rounded-2xl border "
              "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)] "
              "text-[var(--cc-text-primary)]")
   :heading "m-0"
   :trigger (str "flex w-full items-center justify-between px-4 py-3 "
                 "text-left text-sm font-semibold cursor-pointer "
                 "text-[var(--cc-text-accent)] "
                 "hover:bg-[var(--cc-state-hover)] "
                 "disabled:opacity-55 disabled:cursor-not-allowed")
   :icon "text-xs shrink-0"
   :body "border-t border-[var(--cc-border-subtle)] p-4 text-sm"})

(def ^:private tw-table-slots
  {:root "w-full"
   :container (str "overflow-x-auto rounded-2xl border "
                   "border-[var(--cc-border-subtle)] bg-[var(--cc-bg-page)]")
   :table (str "min-w-full border-collapse text-sm "
               "divide-y divide-[var(--cc-border-subtle)]")
   :caption (str "px-4 py-2.5 text-left text-xs font-semibold "
                 "text-[var(--cc-text-secondary)]")
   :thead "bg-[var(--cc-surface)]"
   :tbody "divide-y divide-[var(--cc-border-subtle)]"
   :tr "transition-colors hover:bg-[var(--cc-state-hover)]"
   :th (str "px-4 py-2.5 has-[>button]:p-0 text-left text-xs font-semibold "
            "uppercase tracking-wider text-[var(--cc-text-accent)]")
   :sort-btn (str "flex w-full items-center gap-1.5 px-4 py-2.5 "
                  "text-left text-xs font-semibold uppercase tracking-wider "
                  "cursor-pointer")
   :sort-icon "text-[10px] shrink-0"
   :td "px-4 py-2 whitespace-nowrap text-sm text-[var(--cc-text-primary)]"
   :empty "px-4 py-8 text-center text-sm text-[var(--cc-text-secondary)]"})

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
   :value "m-0 font-medium text-[var(--cc-text-primary)]"
   :empty "text-xs text-[var(--cc-text-secondary)]"})

(defmethod style/resolve-skin [:tailwind-md3 :code-view]
  [_ _ _]
  {:root (str "w-full overflow-auto rounded-2xl border "
              "border-[var(--cc-border-subtle)] bg-[var(--cc-input-bg)] "
              "p-4 font-mono text-xs leading-6 text-[var(--cc-text-primary)]")
   :code ""})

(def ^:private spinner-sizes
  {:sm "h-4 w-4 border-2"
   :md "h-6 w-6 border-2"
   :lg "h-8 w-8 border-[3px]"})

(defmethod style/resolve-skin [:tailwind-md3 :spinner]
  [_ _ {:keys [size tone show-label?]}]
  {:root "inline-flex items-center gap-2 text-[var(--cc-text-secondary)]"
   :ring (style/join-classes
          "inline-block rounded-full border-current border-t-transparent"
          "animate-spin"
          (get spinner-sizes (or size :md) (:md spinner-sizes))
          (case tone
            :primary "text-[var(--cc-primary)]"
            :info "text-[var(--cc-info)]"
            :success "text-[var(--cc-success)]"
            :warning "text-[var(--cc-warning)]"
            :danger "text-[var(--cc-danger)]"
            "text-[var(--cc-primary)]"))
   :label (if show-label? "text-xs font-medium" "sr-only")})

(defmethod style/resolve-skin [:tailwind-md3 :skeleton]
  [_ _ {:keys [variant]}]
  {:root (case variant
           :circle (str "h-10 w-10 rounded-full animate-pulse "
                        "bg-[var(--cc-surface-high)]")
           :rect (str "h-24 w-full rounded-xl animate-pulse "
                      "bg-[var(--cc-surface-high)]")
           "flex flex-col gap-2")
   :line "h-4 w-full rounded-md animate-pulse bg-[var(--cc-surface-high)]"})

(defmethod style/resolve-skin [:tailwind-md3 :empty-state]
  [_ _ _]
  {:root (str "flex flex-col items-center justify-center gap-2 rounded-2xl "
              "border border-dashed border-[var(--cc-border)] "
              "bg-[var(--cc-surface)] p-8 text-center")
   :icon "text-2xl text-[var(--cc-text-secondary)]"
   :title "m-0 text-sm font-semibold text-[var(--cc-text-primary)]"
   :description "m-0 max-w-md text-xs text-[var(--cc-text-secondary)]"
   :actions "mt-2 flex flex-wrap items-center justify-center gap-2"})
