(ns cljs-components.style.tailwind-md3-data-ux
  "Static Tailwind v4 literal slot definitions for Data & UX components."
  (:require [cljs-components.style.core :as style]))

;; Tailwind v4 Oxide requires complete static utility string literals.

(defmethod style/resolve-skin [:tailwind-md3 :virtual-list]
  [_ _ _]
  {:root (str "w-full rounded-2xl border border-[var(--cc-border-subtle)] "
              "bg-[var(--cc-surface)] text-[var(--cc-text-primary)]")
   :inner "relative w-full"
   :spacer-top "w-full pointer-events-none"
   :spacer-bottom "w-full pointer-events-none"
   :row (str "flex items-center px-3 text-sm border-b "
             "border-[var(--cc-border-subtle)] "
             "hover:bg-[var(--cc-state-hover)]")
   :empty "p-8 text-center text-sm text-[var(--cc-text-secondary)]"})

(def ^:private tw-diff-slots
  {:root (str "flex flex-col overflow-hidden rounded-2xl border "
              "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)]")
   :header (str "flex items-center justify-between gap-3 px-4 py-2.5 "
                "border-b border-[var(--cc-border-subtle)] "
                "bg-[var(--cc-surface-high)]")
   :title "text-xs font-semibold text-[var(--cc-text-primary)]"
   :summary "inline-flex items-center gap-1.5 font-mono text-xs font-semibold"
   :added-badge (str "rounded-full px-2 py-0.5 border "
                     "border-[var(--cc-success)] bg-[var(--cc-success-bg)] "
                     "text-[var(--cc-success)]")
   :removed-badge (str "rounded-full px-2 py-0.5 border "
                       "border-[var(--cc-danger)] bg-[var(--cc-error-bg)] "
                       "text-[var(--cc-danger)]")
   :body "overflow-x-auto bg-[var(--cc-input-bg)]"
   :table "w-full border-collapse font-mono text-xs leading-5"
   :row (str "data-[state=add]:bg-[var(--cc-success-bg)] "
             "data-[state=remove]:bg-[var(--cc-error-bg)]")
   :line-num (str "w-10 select-none px-2 py-0.5 text-right align-top "
                  "border-r border-[var(--cc-border-subtle)] "
                  "text-[var(--cc-text-secondary)] opacity-70")
   :marker (str "w-5 select-none px-1 py-0.5 text-center align-top "
                "font-bold text-[var(--cc-text-secondary)] "
                "data-[state=add]:text-[var(--cc-success)] "
                "data-[state=remove]:text-[var(--cc-danger)]")
   :code "px-2 py-0.5 whitespace-pre-wrap break-words align-top"
   :cell (str "w-1/2 px-2 py-0.5 whitespace-pre-wrap break-words align-top "
              "data-[state=add]:bg-[var(--cc-success-bg)] "
              "data-[state=remove]:bg-[var(--cc-error-bg)] "
              "data-[state=empty]:bg-[var(--cc-surface)]")})

(defmethod style/resolve-skin [:tailwind-md3 :diff-viewer]
  [_ _ _]
  tw-diff-slots)

(def ^:private tw-md-slots
  {:root (str "flex flex-col gap-3 text-sm leading-6 "
              "text-[var(--cc-text-primary)]")
   :heading (str "m-0 font-bold tracking-tight text-[var(--cc-text-accent)] "
                 "data-[level=1]:text-2xl data-[level=2]:text-xl "
                 "data-[level=3]:text-lg data-[level=4]:text-base "
                 "data-[level=5]:text-sm data-[level=6]:text-xs")
   :paragraph "m-0"
   :code-inline (str "rounded px-1.5 py-0.5 font-mono text-xs "
                     "bg-[var(--cc-surface-high)] "
                     "text-[var(--cc-text-accent)]")
   :code-block "my-1 overflow-x-auto"
   :blockquote (str "m-0 border-l-4 border-[var(--cc-primary)] pl-4 py-1 "
                    "italic text-[var(--cc-text-secondary)] "
                    "bg-[var(--cc-surface)] rounded-r-lg")
   :list (str "m-0 pl-5 flex flex-col gap-1 "
              "data-[list=unordered]:list-disc "
              "data-[list=ordered]:list-decimal")
   :list-item "pl-0.5"
   :link (str "text-[var(--cc-primary)] underline underline-offset-2 "
              "hover:opacity-80")
   :hr "my-2 border-0 border-t border-[var(--cc-border-subtle)]"
   :table (str "w-full border-collapse text-xs rounded-xl overflow-hidden "
               "border border-[var(--cc-border-subtle)]")
   :th (str "px-3 py-2 text-left font-semibold bg-[var(--cc-surface-high)] "
            "border-b border-[var(--cc-border-subtle)]")
   :td "px-3 py-2 border-b border-[var(--cc-border-subtle)]"})

(defmethod style/resolve-skin [:tailwind-md3 :markdown-view]
  [_ _ _]
  tw-md-slots)

(defmethod style/resolve-skin [:tailwind-md3 :stat-kpi]
  [_ _ _]
  {:root (str "flex flex-col gap-2 rounded-2xl border p-4 "
              "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)] "
              "text-[var(--cc-text-primary)]")
   :header "flex items-center justify-between gap-2"
   :label "text-xs font-semibold text-[var(--cc-text-secondary)]"
   :icon "text-base text-[var(--cc-text-secondary)]"
   :value "text-2xl font-bold tracking-tight"
   :footer "flex flex-wrap items-center gap-2 text-xs"
   :delta (str "inline-flex items-center rounded-full px-2 py-0.5 "
               "font-semibold bg-[var(--cc-surface-high)] "
               "text-[var(--cc-text-secondary)] "
               "data-[state=up]:bg-[var(--cc-success-bg)] "
               "data-[state=up]:text-[var(--cc-success)] "
               "data-[state=down]:bg-[var(--cc-error-bg)] "
               "data-[state=down]:text-[var(--cc-danger)]")
   :hint "text-[var(--cc-text-secondary)]"})

(def ^:private tw-chart-shell-slots
  {:root (str "m-0 flex flex-col gap-3 rounded-2xl border p-4 "
              "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)] "
              "text-[var(--cc-text-primary)]")
   :header "flex flex-wrap items-start justify-between gap-2"
   :caption "flex flex-col gap-0.5"
   :title "text-sm font-semibold text-[var(--cc-text-primary)]"
   :description "text-xs text-[var(--cc-text-secondary)]"
   :toggle-btn (str "rounded-full border px-3 py-1 text-xs font-medium "
                    "cursor-pointer border-[var(--cc-border)] "
                    "text-[var(--cc-text-primary)] "
                    "hover:bg-[var(--cc-state-hover)]")
   :canvas "w-full min-h-40"
   :table-wrap (str "overflow-x-auto rounded-xl border "
                    "border-[var(--cc-border-subtle)]")
   :table "w-full border-collapse text-xs"
   :th (str "px-3 py-2 text-left font-semibold bg-[var(--cc-surface-high)] "
            "border-b border-[var(--cc-border-subtle)]")
   :td "px-3 py-2 border-b border-[var(--cc-border-subtle)]"})

(defmethod style/resolve-skin [:tailwind-md3 :chart-shell]
  [_ _ _]
  tw-chart-shell-slots)

(defmethod style/resolve-skin [:tailwind-md3 :context-menu]
  [_ _ _]
  {:root "relative"
   :target (str "outline-none focus-visible:outline-2 "
                "focus-visible:outline-[var(--cc-focus-ring)]")
   :menu (str "fixed z-50 min-w-48 rounded-2xl border p-1.5 shadow-xl "
              "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)] "
              "text-[var(--cc-text-primary)] focus:outline-none")
   :item (str "flex items-center justify-between gap-4 rounded-xl px-3 py-1.5 "
              "text-sm cursor-pointer select-none "
              "hover:bg-[var(--cc-state-hover)] "
              "data-[state=active]:bg-[var(--cc-surface-high)] "
              "data-[state=active]:text-[var(--cc-text-accent)] "
              "data-[state=disabled]:opacity-45 "
              "data-[state=disabled]:cursor-not-allowed")
   :separator "my-1 h-px bg-[var(--cc-border-subtle)]"
   :label "truncate"
   :shortcut "shrink-0 font-mono text-[11px] text-[var(--cc-text-secondary)]"})

(defmethod style/resolve-skin [:tailwind-md3 :toolbar]
  [_ _ _]
  {:root (str "inline-flex flex-wrap items-center gap-1 rounded-full border "
              "p-1 border-[var(--cc-border-subtle)] bg-[var(--cc-surface)] "
              "data-[orientation=vertical]:flex-col "
              "data-[orientation=vertical]:rounded-2xl")
   :item (str "inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 "
              "text-xs font-medium cursor-pointer transition-colors "
              "motion-reduce:transition-none text-[var(--cc-text-primary)] "
              "hover:bg-[var(--cc-state-hover)] "
              "focus-visible:outline-2 focus-visible:outline-offset-1 "
              "focus-visible:outline-[var(--cc-focus-ring)] "
              "disabled:opacity-45 disabled:cursor-not-allowed")
   :separator "mx-1 h-5 w-px bg-[var(--cc-border-subtle)]"})

(def ^:private tw-scroll-shadow-base
  "pointer-events-none absolute z-10 opacity-0 transition-opacity duration-150")

(def ^:private tw-scroll-area-slots
  {:root (str "relative overflow-hidden rounded-2xl border "
              "border-[var(--cc-border-subtle)]")
   :viewport (str "h-full w-full overflow-auto focus-visible:outline-2 "
                  "focus-visible:outline-[var(--cc-focus-ring)]")
   :content "min-w-full"
   :shadow-top (style/join-classes
                tw-scroll-shadow-base "inset-x-0 top-0 h-4"
                "bg-gradient-to-b from-black/15 to-transparent"
                "data-[state=visible]:opacity-100")
   :shadow-bottom (style/join-classes
                   tw-scroll-shadow-base "inset-x-0 bottom-0 h-4"
                   "bg-gradient-to-t from-black/15 to-transparent"
                   "data-[state=visible]:opacity-100")
   :shadow-start (style/join-classes
                  tw-scroll-shadow-base "inset-y-0 left-0 w-4"
                  "bg-gradient-to-r from-black/15 to-transparent"
                  "data-[state=visible]:opacity-100")
   :shadow-end (style/join-classes
                tw-scroll-shadow-base "inset-y-0 right-0 w-4"
                "bg-gradient-to-l from-black/15 to-transparent"
                "data-[state=visible]:opacity-100")})

(defmethod style/resolve-skin [:tailwind-md3 :scroll-area]
  [_ _ _]
  tw-scroll-area-slots)

(defmethod style/resolve-skin [:tailwind-md3 :form-controller]
  [_ _ _]
  {:root "flex flex-col gap-4 w-full"
   :summary (str "rounded-2xl border p-3.5 text-sm "
                 "border-[var(--cc-danger)] bg-[var(--cc-error-bg)] "
                 "text-[var(--cc-danger)]")
   :summary-title "mb-1.5 text-xs font-bold"
   :summary-list "m-0 pl-4 list-disc flex flex-col gap-0.5 text-xs"
   :summary-item "leading-5"
   :body "flex flex-col gap-3"})
