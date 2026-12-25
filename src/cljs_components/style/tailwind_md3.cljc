(ns cljs-components.style.tailwind-md3
  "Built-in :tailwind-md3 skin with static Tailwind v4 utility literals."
  (:require [cljs-components.style.core :as style]
            [cljs-components.style.tailwind-md3-forms-overlays]
            [cljs-components.style.tailwind-md3-widgets]
            [cljs-components.style.tailwind-md3-data-ux]
            [cljs-components.style.tailwind-md3-primitives]
            [cljs-components.style.tailwind-md3-layout]
            [cljs-components.style.tailwind-md3-controls]))

;; Tailwind v4 Oxide requires complete static utility string literals.
(defmethod style/resolve-skin [:tailwind-md3 :surface]
  [_ _ _]
  {:root (str "rounded-2xl border border-[var(--cc-border-subtle)] "
              "bg-[var(--cc-surface)] text-[var(--cc-text-primary)] "
              "p-5 transition-colors")
   :header "mb-3 flex items-center justify-between gap-2"
   :title (str "text-sm font-semibold tracking-tight "
               "text-[var(--cc-text-accent)]")
   :body "flex flex-col gap-3 text-sm"})

(defmethod style/resolve-skin [:tailwind-md3 :swatch]
  [_ _ _]
  {:root (str "flex items-center gap-3 rounded-xl border "
              "border-[var(--cc-border-subtle)] "
              "bg-[var(--cc-bg-page)] p-2.5")
   :chip (str "h-8 w-8 shrink-0 rounded-lg border "
              "border-[var(--cc-border)]")
   :label (str "truncate text-xs font-medium "
               "text-[var(--cc-text-primary)]")
   :value (str "truncate font-mono text-[11px] "
               "text-[var(--cc-text-secondary)]")})

(defmethod style/resolve-skin [:tailwind-md3 :text-input]
  [_ _ state]
  {:root (if (false? (:input/valid? state))
           (str "w-full rounded-xl border px-3 py-2 text-sm "
                "bg-[var(--cc-input-bg)] text-[var(--cc-text-primary)] "
                "border-[var(--cc-danger)] focus:outline-2 "
                "focus:outline-[var(--cc-danger)]")
           (str "w-full rounded-xl border px-3 py-2 text-sm "
                "bg-[var(--cc-input-bg)] text-[var(--cc-text-primary)] "
                "border-[var(--cc-border)] focus:border-[var(--cc-primary)] "
                "focus:outline-2 focus:outline-[var(--cc-focus-ring)] "
                "disabled:opacity-60 disabled:cursor-not-allowed"))})

(def ^:private tw-field-slots
  {:root "flex flex-col gap-1.5 w-full"
   :label "text-xs font-semibold tracking-wide text-[var(--cc-text-primary)]"
   :required "ml-1 text-[var(--cc-danger)]"
   :helper "text-xs text-[var(--cc-text-secondary)]"
   :prefix "text-xs text-[var(--cc-text-secondary)] shrink-0"
   :input (str "min-w-0 flex-1 bg-transparent text-sm outline-none "
               "text-[var(--cc-text-primary)] disabled:opacity-60 "
               "disabled:cursor-not-allowed")
   :clear-btn (str "rounded-full px-2 py-0.5 text-xs font-medium "
                   "text-[var(--cc-text-secondary)] cursor-pointer "
                   "hover:bg-[var(--cc-state-hover)]")
   :toggle-btn (str "rounded-full px-2 py-0.5 text-xs font-medium "
                    "text-[var(--cc-text-secondary)] cursor-pointer "
                    "hover:bg-[var(--cc-state-hover)]")
   :suffix "text-xs text-[var(--cc-text-secondary)] shrink-0"
   :footer "flex items-start justify-between gap-2 min-h-4"
   :error "text-xs font-medium text-[var(--cc-danger)]"
   :counter "ml-auto font-mono text-xs text-[var(--cc-text-secondary)]"})

(def ^:private tw-field-ctrl-valid
  (str "flex items-center gap-1.5 rounded-xl border px-2.5 py-1.5 "
       "bg-[var(--cc-input-bg)] transition-colors border-[var(--cc-border)] "
       "focus-within:border-[var(--cc-primary)] "
       "focus-within:outline-2 focus-within:outline-offset-1 "
       "focus-within:outline-[var(--cc-focus-ring)]"))

(def ^:private tw-field-ctrl-invalid
  (str "flex items-center gap-1.5 rounded-xl border px-2.5 py-1.5 "
       "bg-[var(--cc-input-bg)] transition-colors border-[var(--cc-danger)] "
       "focus-within:outline-2 focus-within:outline-offset-1 "
       "focus-within:outline-[var(--cc-danger)]"))

(defmethod style/resolve-skin [:tailwind-md3 :text-field]
  [_ _ state]
  (assoc tw-field-slots
         :control (if (false? (:input/valid? state))
                    tw-field-ctrl-invalid
                    tw-field-ctrl-valid)))

(defmethod style/resolve-skin [:tailwind-md3 :textarea]
  [_ _ state]
  {:root (if (false? (:input/valid? state))
           (str "w-full rounded-2xl border p-3 text-sm font-mono "
                "bg-[var(--cc-input-bg)] text-[var(--cc-text-primary)] "
                "border-[var(--cc-danger)] focus:outline-2 "
                "focus:outline-[var(--cc-danger)]")
           (str "w-full rounded-2xl border p-3 text-sm font-mono "
                "bg-[var(--cc-input-bg)] text-[var(--cc-text-primary)] "
                "border-[var(--cc-border)] focus:border-[var(--cc-primary)] "
                "focus:outline-2 focus:outline-[var(--cc-focus-ring)] "
                "disabled:opacity-60 disabled:cursor-not-allowed"))})

(def ^:private tw-code-slots
  {:toolbar (str "flex items-center justify-between gap-2 border-b "
                 "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)] "
                 "px-3 py-1.5 text-xs")
   :format-label "font-mono font-semibold text-[var(--cc-text-secondary)]"
   :actions "flex items-center gap-2"
   :action-btn (str "rounded-full border border-[var(--cc-border)] px-2.5 "
                    "py-0.5 text-xs font-medium cursor-pointer "
                    "text-[var(--cc-text-primary)] "
                    "hover:bg-[var(--cc-state-hover)]")
   :editor-wrap "flex min-h-32 overflow-auto"
   :gutter (str "shrink-0 select-none border-r "
                "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)] "
                "py-3 pl-2 pr-2.5 text-right font-mono text-xs leading-6 "
                "text-[var(--cc-text-secondary)]")
   :layer-wrap "relative grid flex-1 min-w-0"
   :highlight (str "col-start-1 row-start-1 m-0 p-3 font-mono text-xs "
                   "leading-6 whitespace-pre-wrap break-words "
                   "pointer-events-none select-none overflow-hidden")
   :input (str "col-start-1 row-start-1 relative z-10 "
               "m-0 h-full w-full resize-none overflow-hidden border-0 p-3 "
               "bg-transparent font-mono text-xs leading-6 "
               "whitespace-pre-wrap break-words focus:outline-none "
               "text-transparent caret-[var(--cc-text-primary)] "
               "[-webkit-text-fill-color:transparent] "
               "selection:bg-[var(--cc-primary)]/30 "
               "selection:text-transparent "
               "selection:[-webkit-text-fill-color:transparent]")
   :diagnostics (str "flex flex-wrap gap-2 border-t "
                     "border-[var(--cc-border-subtle)] "
                     "bg-[var(--cc-surface)] px-3 py-1.5 text-xs font-mono")
   :diag-ok "[color:var(--cc-success)]"
   :diag-item (str "rounded border border-[var(--cc-danger)] "
                   "bg-[var(--cc-error-bg)] px-2 py-0.5 "
                   "text-[var(--cc-danger)] "
                   "data-[severity=warning]:border-[var(--cc-warning)] "
                   "data-[severity=warning]:bg-[var(--cc-warning-bg)] "
                   "data-[severity=warning]:text-[var(--cc-warning)] "
                   "data-[severity=info]:border-[var(--cc-info)] "
                   "data-[severity=info]:bg-[var(--cc-info-bg)] "
                   "data-[severity=info]:text-[var(--cc-info)]")})

(defmethod style/resolve-skin [:tailwind-md3 :code-input]
  [_ _ state]
  (assoc tw-code-slots
         :root (if (false? (:input/valid? state))
                 (str "flex flex-col overflow-hidden rounded-2xl border "
                      "border-[var(--cc-danger)] bg-[var(--cc-input-bg)]")
                 (str "flex flex-col overflow-hidden rounded-2xl border "
                      "border-[var(--cc-border)] bg-[var(--cc-input-bg)]"))))
