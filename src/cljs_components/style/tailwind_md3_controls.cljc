(ns cljs-components.style.tailwind-md3-controls
  "Static Tailwind v4 literal slot definitions for controls controls & utils."
  (:require [cljs-components.style.core :as style]))

;; Tailwind v4 Oxide requires complete static utility string literals.
(def ^:private tw-controls-slots
  {:root (str "flex flex-col gap-3.5 rounded-2xl border p-4 "
              "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)]")
   :row "flex flex-col gap-1.5"
   :label (str "flex items-center justify-between gap-2 text-xs "
               "font-semibold text-[var(--cc-text-primary)]")
   :helper "text-xs text-[var(--cc-text-secondary)]"
   :value "font-mono text-xs font-medium text-[var(--cc-text-secondary)]"
   :range "w-full cursor-pointer accent-[var(--cc-primary)]"
   :toggle-row (str "inline-flex items-center gap-2 text-sm cursor-pointer "
                    "text-[var(--cc-text-primary)]")
   :switch "m-0 cursor-pointer accent-[var(--cc-primary)]"
   :choice-group "flex flex-wrap gap-1.5"
   :choice-btn (str "rounded-full border px-3 py-1 text-xs font-medium "
                    "cursor-pointer border-[var(--cc-border)] "
                    "text-[var(--cc-text-primary)] "
                    "hover:bg-[var(--cc-state-hover)] "
                    "aria-pressed:border-[var(--cc-primary)] "
                    "aria-pressed:bg-[var(--cc-primary)] "
                    "aria-pressed:text-[var(--cc-on-primary)]")
   :reset-btn (str "self-start rounded-full border px-3 py-1.5 text-xs "
                   "font-semibold cursor-pointer "
                   "border-[var(--cc-border)] text-[var(--cc-text-primary)] "
                   "hover:bg-[var(--cc-state-hover)]")})

(defmethod style/resolve-skin [:tailwind-md3 :controls]
  [_ _ _]
  tw-controls-slots)

(defmethod style/resolve-skin [:tailwind-md3 :edn-inspector]
  [_ _ _]
  {:root (str "flex flex-col gap-2 rounded-2xl border p-3.5 "
              "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)]")
   :header "flex items-center justify-between gap-2"
   :title (str "m-0 text-xs font-bold uppercase tracking-wider "
               "text-[var(--cc-text-secondary)]")
   :meta "font-mono text-xs text-[var(--cc-text-secondary)]"
   :pre ""})

(def ^:private tw-ov-btn
  (str "rounded-full border px-3 py-1 text-xs font-semibold cursor-pointer "
       "border-[var(--cc-border-subtle)] text-[var(--cc-text-primary)] "
       "hover:bg-[var(--cc-state-hover)] "
       "aria-expanded:border-[var(--cc-primary)] "
       "aria-expanded:bg-[var(--cc-surface-high)] "
       "aria-expanded:text-[var(--cc-text-accent)] "
       "aria-pressed:border-[var(--cc-primary)] "
       "aria-pressed:bg-[var(--cc-surface-high)] "
       "aria-pressed:text-[var(--cc-text-accent)]"))

(defmethod style/resolve-skin [:tailwind-md3 :overlay]
  [_ _ state]
  {:root (if (#{:theater :fullscreen} (:overlay/stage-mode state))
           (str "fixed inset-3 z-40 flex flex-col gap-3 overflow-auto "
                "rounded-2xl border p-4 border-[var(--cc-border)] "
                "bg-[var(--cc-bg-page)]")
           "flex flex-col gap-3")
   :mini-bar (str "inline-flex w-fit items-center gap-1.5 rounded-full "
                  "border p-1 border-[var(--cc-border-subtle)] "
                  "bg-[var(--cc-surface)]")
   :toolbar (str "inline-flex w-fit flex-wrap items-center gap-1.5 "
                 "rounded-full border px-2 py-1.5 "
                 "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)]")
   :btn tw-ov-btn
   :drawer (str "flex max-w-sm flex-col gap-3 rounded-2xl border p-4 "
                "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)]")
   :drawer-header "flex items-center justify-between gap-2"
   :title "text-sm font-bold text-[var(--cc-text-accent)]"
   :nav-group "flex items-center gap-1.5"})

(defmethod style/resolve-skin [:tailwind-md3 :icon]
  [_ _ _]
  {:icon "inline-block shrink-0 align-middle"})
