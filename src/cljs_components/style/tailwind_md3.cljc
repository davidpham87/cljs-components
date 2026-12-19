(ns cljs-components.style.tailwind-md3
  "Built-in :tailwind-md3 skin with static Tailwind v4 utility literals."
  (:require [cljs-components.style.core :as style]))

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
