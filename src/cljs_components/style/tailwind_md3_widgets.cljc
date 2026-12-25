(ns cljs-components.style.tailwind-md3-widgets
  "Static Tailwind v4 literal slot definitions for widgets and pickers."
  (:require [cljs-components.style.core :as style]))

;; Tailwind v4 Oxide requires complete static utility string literals.

(def ^:private tw-accordion-slots
  {:root (str "flex flex-col divide-y divide-[var(--cc-border-subtle)] "
              "rounded-2xl border border-[var(--cc-border-subtle)] "
              "bg-[var(--cc-surface)] overflow-hidden")
   :item "flex flex-col"
   :heading "m-0"
   :trigger (str "flex w-full items-center justify-between gap-2 px-4 py-3 "
                 "text-left text-sm font-semibold cursor-pointer "
                 "text-[var(--cc-text-primary)] transition-colors "
                 "hover:bg-[var(--cc-state-hover)] "
                 "disabled:opacity-55 disabled:cursor-not-allowed "
                 "focus-visible:outline-2 focus-visible:outline-offset-[-2px] "
                 "focus-visible:outline-[var(--cc-focus-ring)]")
   :indicator (str "inline-flex shrink-0 text-xs "
                   "text-[var(--cc-text-secondary)] "
                   "transition-transform motion-reduce:transition-none "
                   "after:content-['▾'] data-[state=open]:rotate-180")
   :panel "border-t border-[var(--cc-border-subtle)] bg-[var(--cc-bg-page)]"
   :panel-body "px-4 py-3 text-sm text-[var(--cc-text-secondary)]"})

(defmethod style/resolve-skin [:tailwind-md3 :accordion]
  [_ _ _]
  tw-accordion-slots)

(defmethod style/resolve-skin [:tailwind-md3 :breadcrumb]
  [_ _ _]
  {:root "flex items-center text-xs text-[var(--cc-text-secondary)]"
   :list "flex flex-wrap items-center gap-1.5 list-none m-0 p-0"
   :item "inline-flex items-center gap-1.5"
   :link (str "rounded px-1 py-0.5 text-[var(--cc-text-secondary)] "
              "no-underline cursor-pointer hover:text-[var(--cc-text-primary)] "
              "hover:underline")
   :current "font-semibold text-[var(--cc-text-primary)]"
   :separator "select-none text-[var(--cc-text-secondary)] opacity-60"
   :ellipsis "px-1 select-none text-[var(--cc-text-secondary)]"})

(def ^:private tw-avatar-sizes
  {:xs "h-6 w-6 text-[10px]"
   :sm "h-8 w-8 text-xs"
   :md "h-10 w-10 text-sm"
   :lg "h-14 w-14 text-base"})

(def ^:private tw-avatar-status
  {:online "bg-[var(--cc-success)]"
   :offline "bg-[var(--cc-border)]"
   :busy "bg-[var(--cc-danger)]"
   :away "bg-[var(--cc-warning)]"})

(defmethod style/resolve-skin [:tailwind-md3 :avatar]
  [_ _ {:avatar/keys [size shape status]}]
  (let [sh-cls (if (= :square shape) "rounded-xl" "rounded-full")]
    {:root (style/join-classes
            "relative inline-flex shrink-0 items-center justify-center"
            "font-semibold select-none border border-[var(--cc-border-subtle)]"
            "bg-[var(--cc-surface-high)] text-[var(--cc-text-accent)]"
            sh-cls
            (get tw-avatar-sizes (or size :md) (:md tw-avatar-sizes)))
     :image (style/join-classes "h-full w-full object-cover" sh-cls)
     :fallback "inline-flex items-center justify-center leading-none"
     :status (style/join-classes
              "absolute bottom-0 right-0 h-2.5 w-2.5 rounded-full"
              "ring-2 ring-[var(--cc-surface)]"
              (get tw-avatar-status status "bg-[var(--cc-border)]"))}))

(def ^:private tw-slider-slots
  {:root "flex w-full flex-col gap-2"
   :label (str "flex items-center justify-between gap-2 text-xs "
               "font-semibold text-[var(--cc-text-primary)]")
   :value "font-mono font-medium text-[var(--cc-text-secondary)]"
   :track (str "relative h-2 w-full rounded-full cursor-pointer select-none "
               "bg-[var(--cc-border-subtle)] touch-none "
               "data-[state=disabled]:opacity-55 "
               "data-[state=disabled]:cursor-not-allowed")
   :range "absolute inset-y-0 rounded-full bg-[var(--cc-primary)]"
   :thumb (str "absolute top-1/2 h-4.5 w-4.5 -translate-x-1/2 -translate-y-1/2 "
               "rounded-full border-2 border-[var(--cc-primary)] "
               "bg-[var(--cc-surface)] shadow-sm cursor-grab "
               "active:cursor-grabbing focus-visible:outline-2 "
               "focus-visible:outline-offset-2 "
               "focus-visible:outline-[var(--cc-focus-ring)] "
               "data-[state=disabled]:cursor-not-allowed")
   :marks "relative mt-1 h-4 w-full"
   :mark (str "absolute top-0 -translate-x-1/2 whitespace-nowrap "
              "text-[11px] text-[var(--cc-text-secondary)]")})

(defmethod style/resolve-skin [:tailwind-md3 :slider]
  [_ _ _]
  tw-slider-slots)

(def ^:private tw-tag-input-slots
  {:root "relative flex w-full flex-col gap-1.5"
   :label "text-xs font-semibold tracking-wide text-[var(--cc-text-primary)]"
   :control (str "flex flex-wrap items-center gap-1.5 rounded-xl border "
                 "px-2.5 py-1.5 border-[var(--cc-border)] "
                 "bg-[var(--cc-input-bg)] "
                 "focus-within:border-[var(--cc-primary)] "
                 "focus-within:outline-2 focus-within:outline-offset-1 "
                 "focus-within:outline-[var(--cc-focus-ring)] "
                 "data-[state=invalid]:border-[var(--cc-danger)] "
                 "data-[state=disabled]:opacity-55")
   :list "flex flex-wrap items-center gap-1.5 list-none m-0 p-0"
   :tag (str "inline-flex items-center gap-1 rounded-full border px-2 py-0.5 "
             "text-xs font-medium border-[var(--cc-border-subtle)] "
             "bg-[var(--cc-surface-high)] text-[var(--cc-text-primary)]")
   :tag-label "truncate max-w-40"
   :remove-btn (str "inline-flex h-4 w-4 items-center justify-center "
                    "rounded-full text-[11px] cursor-pointer "
                    "text-[var(--cc-text-secondary)] "
                    "hover:bg-[var(--cc-state-hover)]")
   :input (str "min-w-24 flex-1 bg-transparent text-sm outline-none "
               "text-[var(--cc-text-primary)] "
               "disabled:cursor-not-allowed")
   :suggestions (str "flex flex-col gap-0.5 rounded-xl border p-1 shadow-md "
                     "list-none m-0 border-[var(--cc-border-subtle)] "
                     "bg-[var(--cc-surface)]")
   :suggestion (str "w-full rounded-lg px-2.5 py-1 text-left text-xs "
                    "cursor-pointer text-[var(--cc-text-primary)] "
                    "hover:bg-[var(--cc-state-hover)]")
   :error "text-xs font-medium text-[var(--cc-danger)]"
   :status "sr-only"})

(defmethod style/resolve-skin [:tailwind-md3 :tag-input]
  [_ _ _]
  tw-tag-input-slots)

(defmethod style/resolve-skin [:tailwind-md3 :toggle-group]
  [_ _ _]
  {:root (str "inline-flex w-fit items-center gap-1 rounded-full border p-1 "
              "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)] "
              "data-[orientation=vertical]:flex-col "
              "data-[orientation=vertical]:rounded-2xl")
   :item (str "rounded-full px-3 py-1 text-xs font-medium cursor-pointer "
              "transition-colors text-[var(--cc-text-secondary)] "
              "hover:bg-[var(--cc-state-hover)] "
              "data-[state=on]:bg-[var(--cc-primary)] "
              "data-[state=on]:text-[var(--cc-on-primary)] "
              "disabled:opacity-45 disabled:cursor-not-allowed")})

(def ^:private tw-inline-edit-slots
  {:root "inline-flex flex-col gap-1"
   :trigger (str "inline-flex items-center rounded-lg border "
                 "border-transparent px-2 py-1 text-left text-sm "
                 "cursor-pointer text-[var(--cc-text-primary)] "
                 "hover:border-[var(--cc-border-subtle)] "
                 "hover:bg-[var(--cc-state-hover)]")
   :form "flex flex-wrap items-center gap-1.5"
   :input (str "min-w-36 rounded-lg border px-2.5 py-1 text-sm "
               "border-[var(--cc-primary)] bg-[var(--cc-input-bg)] "
               "text-[var(--cc-text-primary)] outline-none "
               "focus:outline-2 focus:outline-[var(--cc-focus-ring)]")
   :actions "inline-flex items-center gap-1"
   :save-btn (str "rounded-full border px-2.5 py-0.5 text-xs font-semibold "
                  "cursor-pointer border-[var(--cc-primary)] "
                  "bg-[var(--cc-primary)] text-[var(--cc-on-primary)]")
   :cancel-btn (str "rounded-full border px-2.5 py-0.5 text-xs font-medium "
                    "cursor-pointer border-[var(--cc-border)] "
                    "text-[var(--cc-text-secondary)] "
                    "hover:bg-[var(--cc-state-hover)]")
   :error "text-xs font-medium text-[var(--cc-danger)]"})

(defmethod style/resolve-skin [:tailwind-md3 :inline-edit]
  [_ _ _]
  tw-inline-edit-slots)

(def ^:private tw-command-slots
  {:dialog (str "mx-auto mt-20 w-[min(36rem,calc(100dvw-2rem))] p-0 "
                "rounded-2xl border border-[var(--cc-border-subtle)] "
                "bg-[var(--cc-surface)] text-[var(--cc-text-primary)] "
                "shadow-2xl backdrop:bg-black/45 overflow-hidden")
   :panel "flex flex-col max-h-[70dvh]"
   :input-wrap (str "border-b border-[var(--cc-border-subtle)] "
                    "px-3.5 py-2.5 bg-[var(--cc-input-bg)]")
   :input (str "w-full bg-transparent text-sm outline-none "
               "text-[var(--cc-text-primary)]")
   :list "flex-1 overflow-y-auto p-1.5 list-none m-0"
   :group "flex flex-col gap-0.5"
   :group-label (str "px-2.5 py-1 text-[11px] font-bold uppercase "
                     "tracking-wider text-[var(--cc-text-secondary)]")
   :item (str "flex items-center justify-between gap-3 rounded-xl px-3 py-2 "
              "text-sm cursor-pointer select-none "
              "hover:bg-[var(--cc-state-hover)] "
              "data-[state=active]:bg-[var(--cc-surface-high)] "
              "data-[state=active]:text-[var(--cc-text-accent)] "
              "data-[state=disabled]:opacity-45 "
              "data-[state=disabled]:cursor-not-allowed")
   :label "truncate"
   :shortcut "shrink-0 font-mono text-[11px] text-[var(--cc-text-secondary)]"
   :empty "px-3 py-6 text-center text-xs text-[var(--cc-text-secondary)]"})

(defmethod style/resolve-skin [:tailwind-md3 :command-palette]
  [_ _ _]
  tw-command-slots)

(def ^:private tw-dp-slots
  {:root "relative inline-flex flex-col gap-1.5"
   :trigger (str "inline-flex items-center justify-between gap-2 rounded-xl "
                 "border px-3 py-1.5 text-sm cursor-pointer "
                 "border-[var(--cc-border)] bg-[var(--cc-input-bg)] "
                 "text-[var(--cc-text-primary)] "
                 "hover:bg-[var(--cc-state-hover)]")
   :popover (str "z-50 w-72 rounded-2xl border p-3 shadow-lg "
                 "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)] "
                 "text-[var(--cc-text-primary)]")
   :header "mb-2 flex items-center justify-between gap-2"
   :month-label "text-sm font-semibold text-[var(--cc-text-primary)]"
   :nav-btn (str "inline-flex h-7 w-7 items-center justify-center "
                 "rounded-full border border-[var(--cc-border-subtle)] "
                 "text-sm cursor-pointer hover:bg-[var(--cc-state-hover)]")
   :grid "flex flex-col gap-1"
   :weekday (str "inline-flex h-7 w-9 items-center justify-center text-[11px] "
                 "font-semibold text-[var(--cc-text-secondary)]")
   :week "grid grid-cols-7 gap-0.5"
   :day (str "inline-flex h-8 w-9 items-center justify-center rounded-lg "
             "text-xs font-medium cursor-pointer transition-colors "
             "hover:bg-[var(--cc-state-hover)] "
             "data-[in-month=false]:opacity-40 "
             "data-[state=in-range]:bg-[var(--cc-surface-high)] "
             "data-[state=in-range]:text-[var(--cc-text-accent)] "
             "data-[state=selected]:bg-[var(--cc-primary)] "
             "data-[state=selected]:text-[var(--cc-on-primary)] "
             "data-[state=focused]:outline-2 "
             "data-[state=focused]:outline-[var(--cc-focus-ring)] "
             "disabled:opacity-35 disabled:cursor-not-allowed")
   :footer (str "mt-2 flex items-center justify-between gap-2 border-t pt-2 "
                "border-[var(--cc-border-subtle)]")
   :today-btn (str "rounded-full px-2.5 py-0.5 text-xs font-medium "
                   "cursor-pointer text-[var(--cc-primary)] "
                   "hover:bg-[var(--cc-state-hover)]")
   :clear-btn (str "rounded-full px-2.5 py-0.5 text-xs font-medium "
                   "cursor-pointer text-[var(--cc-text-secondary)] "
                   "hover:bg-[var(--cc-state-hover)]")})

(defmethod style/resolve-skin [:tailwind-md3 :date-picker]
  [_ _ _]
  tw-dp-slots)

(defmethod style/resolve-skin [:tailwind-md3 :tree-view]
  [_ _ _]
  {:root (str "flex flex-col gap-0.5 rounded-2xl border p-2 list-none m-0 "
              "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)] "
              "text-sm text-[var(--cc-text-primary)]")
   :group "flex flex-col gap-0.5 pl-4 list-none m-0"
   :item (str "flex flex-wrap items-center gap-1 rounded-lg px-2 py-1 "
              "cursor-pointer select-none hover:bg-[var(--cc-state-hover)] "
              "aria-selected:bg-[var(--cc-surface-high)] "
              "aria-selected:text-[var(--cc-text-accent)] "
              "aria-selected:font-medium "
              "aria-disabled:opacity-45 aria-disabled:cursor-not-allowed")
   :toggle (str "inline-flex h-4 w-4 shrink-0 items-center justify-center "
                "text-[10px] text-[var(--cc-text-secondary)]")
   :icon "inline-flex shrink-0 text-xs"
   :label "truncate flex-1"})

(def ^:private tw-stepper-slots
  {:root "flex flex-col gap-4 w-full"
   :list "flex flex-wrap items-start gap-2 list-none m-0 p-0"
   :step "flex flex-1 min-w-36 items-center gap-2"
   :trigger (str "flex items-center gap-2.5 text-left cursor-pointer "
                 "rounded-xl px-2 py-1 hover:bg-[var(--cc-state-hover)] "
                 "disabled:opacity-50 disabled:cursor-not-allowed")
   :indicator (str "inline-flex h-7 w-7 shrink-0 items-center justify-center "
                   "rounded-full border text-xs font-bold "
                   "border-[var(--cc-border)] text-[var(--cc-text-secondary)] "
                   "data-[state=current]:border-[var(--cc-primary)] "
                   "data-[state=current]:bg-[var(--cc-primary)] "
                   "data-[state=current]:text-[var(--cc-on-primary)] "
                   "data-[state=completed]:border-[var(--cc-success)] "
                   "data-[state=completed]:bg-[var(--cc-success)] "
                   "data-[state=completed]:text-white "
                   "data-[state=error]:border-[var(--cc-danger)] "
                   "data-[state=error]:bg-[var(--cc-danger)] "
                   "data-[state=error]:text-white")
   :content "flex flex-col"
   :title "text-xs font-semibold text-[var(--cc-text-primary)]"
   :description "text-[11px] text-[var(--cc-text-secondary)]"
   :connector (str "h-px flex-1 min-w-4 bg-[var(--cc-border-subtle)] "
                   "data-[state=completed]:bg-[var(--cc-success)]")
   :actions "flex items-center gap-2"
   :prev-btn (str "rounded-full border px-4 py-1.5 text-xs font-semibold "
                  "cursor-pointer border-[var(--cc-border)] "
                  "text-[var(--cc-text-primary)] "
                  "hover:bg-[var(--cc-state-hover)] "
                  "disabled:opacity-45 disabled:cursor-not-allowed")
   :next-btn (str "rounded-full border px-4 py-1.5 text-xs font-semibold "
                  "cursor-pointer border-[var(--cc-primary)] "
                  "bg-[var(--cc-primary)] text-[var(--cc-on-primary)] "
                  "disabled:opacity-45 disabled:cursor-not-allowed")})

(defmethod style/resolve-skin [:tailwind-md3 :stepper]
  [_ _ _]
  tw-stepper-slots)

(def ^:private tw-sheet-dialog
  (str "fixed m-0 p-0 border-[var(--cc-border-subtle)] "
       "bg-[var(--cc-surface)] text-[var(--cc-text-primary)] shadow-2xl "
       "backdrop:bg-black/45 open:flex open:flex-col "
       "data-[side=end]:inset-y-0 data-[side=end]:right-0 "
       "data-[side=end]:left-auto data-[side=end]:h-dvh "
       "data-[side=end]:w-[min(24rem,90dvw)] data-[side=end]:max-h-none "
       "data-[side=end]:border-l "
       "data-[side=start]:inset-y-0 data-[side=start]:left-0 "
       "data-[side=start]:right-auto data-[side=start]:h-dvh "
       "data-[side=start]:w-[min(24rem,90dvw)] data-[side=start]:max-h-none "
       "data-[side=start]:border-r "
       "data-[side=bottom]:inset-x-0 data-[side=bottom]:bottom-0 "
       "data-[side=bottom]:top-auto data-[side=bottom]:w-full "
       "data-[side=bottom]:max-w-none data-[side=bottom]:max-h-[85dvh] "
       "data-[side=bottom]:border-t data-[side=bottom]:rounded-t-2xl "
       "data-[side=top]:inset-x-0 data-[side=top]:top-0 "
       "data-[side=top]:bottom-auto data-[side=top]:w-full "
       "data-[side=top]:max-w-none data-[side=top]:max-h-[85dvh] "
       "data-[side=top]:border-b data-[side=top]:rounded-b-2xl"))

(defmethod style/resolve-skin [:tailwind-md3 :sheet]
  [_ _ _]
  {:dialog tw-sheet-dialog
   :panel "flex flex-col h-full w-full min-h-0"
   :header (str "flex items-center justify-between gap-2 px-5 py-4 border-b "
                "border-[var(--cc-border-subtle)]")
   :title "m-0 text-base font-bold text-[var(--cc-text-accent)]"
   :close-btn (str "inline-flex h-8 w-8 items-center justify-center "
                   "rounded-full border border-[var(--cc-border-subtle)] "
                   "cursor-pointer text-[var(--cc-text-secondary)] "
                   "hover:bg-[var(--cc-state-hover)]")
   :description "m-0 px-5 pt-3 text-sm text-[var(--cc-text-secondary)]"
   :body "flex-1 overflow-y-auto px-5 py-4"
   :footer (str "flex items-center justify-end gap-2 px-5 py-3 border-t "
                "border-[var(--cc-border-subtle)]")})
