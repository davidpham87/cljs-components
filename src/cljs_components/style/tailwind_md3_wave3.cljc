(ns cljs-components.style.tailwind-md3-wave3
  "Static Tailwind v4 literal slot definitions for Wave 3 layout & nav."
  (:require [cljs-components.style.core :as style]))

;; Tailwind v4 Oxide requires complete static utility string literals.
(defmethod style/resolve-skin [:tailwind-md3 :layout]
  [_ _ _]
  {:root "flex-1 min-h-0 min-w-0"
   :page (str "flex flex-col min-h-dvh w-full "
              "bg-[var(--cc-bg-page)] text-[var(--cc-text-primary)]")
   :container "w-full max-w-7xl mx-auto px-4 md:px-6"
   :section "py-6"
   :grid "grid gap-5"
   :flex-row "flex items-center gap-3"
   :flex-col "flex flex-col gap-3"
   :header "mb-5"
   :main "flex-1 min-h-0 min-w-0"})

(defmethod style/resolve-skin [:tailwind-md3 :page-header]
  [_ _ _]
  {:root (str "flex flex-wrap items-end justify-between gap-4 pb-4 "
              "border-b border-[var(--cc-border-subtle)]")
   :title (str "m-0 text-2xl font-bold tracking-tight "
               "text-[var(--cc-text-accent)]")
   :subtitle "m-0 mt-1 text-sm text-[var(--cc-text-secondary)]"
   :actions "flex items-center gap-2"})

(defmethod style/resolve-skin [:tailwind-md3 :section-header]
  [_ _ _]
  {:root "flex items-center justify-between gap-3 mb-3"
   :title "m-0 text-base font-semibold text-[var(--cc-text-primary)]"
   :description "m-0 mt-0.5 text-xs text-[var(--cc-text-secondary)]"
   :actions "flex items-center gap-2"})

(defmethod style/resolve-skin [:tailwind-md3 :tool-view]
  [_ _ _]
  {:root (str "flex flex-col gap-4 rounded-2xl border p-4 "
              "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)]")
   :toolbar (str "flex flex-wrap items-center justify-between gap-2 pb-3 "
                 "border-b border-[var(--cc-border-subtle)]")
   :title "m-0 text-base font-semibold text-[var(--cc-text-primary)]"
   :actions "flex items-center gap-2"
   :body "min-w-0 flex-1"})

(def ^:private tw-split-slots
  {:root (str "flex flex-col h-full w-full overflow-hidden rounded-2xl "
              "border border-[var(--cc-border-subtle)] "
              "bg-[var(--cc-bg-page)]")
   :mobile-bar (str "flex lg:hidden gap-1 p-2 border-b "
                    "border-[var(--cc-border-subtle)] "
                    "bg-[var(--cc-surface)]")
   :mobile-tab (str "relative flex-1 rounded-full px-3 py-1.5 text-xs "
                    "font-medium cursor-pointer text-[var(--cc-text-secondary)] "
                    "aria-selected:bg-[var(--cc-surface-high)] "
                    "aria-selected:text-[var(--cc-text-accent)] "
                    "aria-selected:after:content-[''] "
                    "aria-selected:after:absolute "
                    "aria-selected:after:inset-x-3 "
                    "aria-selected:after:bottom-0 "
                    "aria-selected:after:border-b-2 "
                    "aria-selected:after:border-[var(--cc-primary)]")
   :desktop-bar (str "hidden lg:flex items-center justify-end px-3 py-1.5 "
                     "border-b border-[var(--cc-border-subtle)] "
                     "bg-[var(--cc-surface)]")
   :mode-group (str "inline-flex gap-1 p-0.5 rounded-full border "
                    "border-[var(--cc-border-subtle)]")
   :mode-btn (str "rounded-full px-3 py-1 text-xs font-medium cursor-pointer "
                  "text-[var(--cc-text-secondary)] "
                  "aria-pressed:bg-[var(--cc-surface-high)] "
                  "aria-pressed:text-[var(--cc-text-accent)]")
   :panes "flex flex-col lg:flex-row flex-1 min-h-0 overflow-hidden"
   :pane "min-h-0 overflow-auto p-4"})

(defmethod style/resolve-skin [:tailwind-md3 :split-view]
  [_ _ _]
  tw-split-slots)

(def ^:private tw-tab-link
  (str "relative flex-none inline-flex items-center gap-1.5 px-3.5 py-2.5 "
       "text-sm font-medium whitespace-nowrap cursor-pointer "
       "text-[var(--cc-text-secondary)] hover:text-[var(--cc-text-primary)] "
       "hover:bg-[var(--cc-state-hover)] "
       "disabled:opacity-45 disabled:cursor-not-allowed "
       "aria-selected:text-[var(--cc-primary)] "
       "aria-selected:after:content-[''] aria-selected:after:absolute "
       "aria-selected:after:inset-x-0 aria-selected:after:bottom-0 "
       "aria-selected:after:border-b-[3px] "
       "aria-selected:after:border-[var(--cc-primary)]"))

(defmethod style/resolve-skin [:tailwind-md3 :tabs]
  [_ _ _]
  {:root "flex flex-col w-full"
   :tablist (str "flex flex-nowrap gap-1 overflow-x-auto border-b "
                 "border-[var(--cc-border-subtle)]")
   :tab tw-tab-link
   :panel "outline-offset-[-2px]"
   :panel-body (str "rounded-b-2xl border border-t-0 p-4 "
                    "border-[var(--cc-border-subtle)] "
                    "bg-[var(--cc-surface)]")})

(def ^:private tw-nav-tab-link
  (str "relative flex-none inline-flex items-center gap-1.5 px-3.5 py-2.5 "
       "text-sm font-medium whitespace-nowrap no-underline cursor-pointer "
       "text-[var(--cc-text-secondary)] hover:text-[var(--cc-text-primary)] "
       "hover:bg-[var(--cc-state-hover)] "
       "aria-[current=page]:text-[var(--cc-primary)] "
       "aria-[current=page]:after:content-[''] "
       "aria-[current=page]:after:absolute "
       "aria-[current=page]:after:inset-x-0 "
       "aria-[current=page]:after:bottom-0 "
       "aria-[current=page]:after:border-b-[3px] "
       "aria-[current=page]:after:border-[var(--cc-primary)]"))

(defmethod style/resolve-skin [:tailwind-md3 :nav-tabs]
  [_ _ _]
  {:root "w-full"
   :list (str "flex flex-nowrap gap-1 overflow-x-auto list-none m-0 p-0 "
              "border-b border-[var(--cc-border-subtle)]")
   :item ""
   :link tw-nav-tab-link})

(def ^:private tw-sidebar-link
  (str "relative flex items-center justify-between gap-2 w-full rounded-xl "
       "px-3 py-2 text-left text-sm no-underline cursor-pointer "
       "text-[var(--cc-text-primary)] hover:bg-[var(--cc-state-hover)] "
       "aria-[current=page]:bg-[var(--cc-surface-high)] "
       "aria-[current=page]:text-[var(--cc-text-accent)] "
       "aria-[current=page]:font-semibold "
       "aria-[current=page]:before:content-[''] "
       "aria-[current=page]:before:absolute "
       "aria-[current=page]:before:inset-y-1.5 "
       "aria-[current=page]:before:left-0 "
       "aria-[current=page]:before:border-l-[3px] "
       "aria-[current=page]:before:border-[var(--cc-primary)]"))

(defmethod style/resolve-skin [:tailwind-md3 :sidebar]
  [_ _ _]
  {:root (str "flex flex-col gap-2 rounded-2xl border p-3 "
              "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)]")
   :list "flex flex-col gap-1 list-none m-0 p-0"
   :item ""
   :link tw-sidebar-link
   :label "truncate"
   :badge (str "shrink-0 rounded-full border px-2 py-0.5 text-[11px] "
               "font-semibold border-[var(--cc-border-subtle)] "
               "text-[var(--cc-text-secondary)]")
   :meta "text-xs text-[var(--cc-text-secondary)]"})

(def ^:private tw-icon-btn
  (str "inline-flex h-9 w-9 shrink-0 items-center justify-center "
       "rounded-full border border-[var(--cc-border-subtle)] "
       "text-[var(--cc-text-primary)] cursor-pointer "
       "hover:bg-[var(--cc-state-hover)]"))

(def ^:private tw-topbar-link
  (str "relative inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 "
       "text-sm font-medium whitespace-nowrap no-underline cursor-pointer "
       "text-[var(--cc-text-primary)] hover:bg-[var(--cc-state-hover)] "
       "aria-[current=page]:bg-[var(--cc-surface-high)] "
       "aria-[current=page]:text-[var(--cc-text-accent)] "
       "aria-[current=page]:font-semibold"))

(defmethod style/resolve-skin [:tailwind-md3 :top-bar]
  [_ _ _]
  {:root (str "flex items-center gap-3 min-h-14 px-4 border-b "
              "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)]")
   :menu-btn tw-icon-btn
   :brand "font-bold tracking-tight whitespace-nowrap text-[var(--cc-text-accent)]"
   :nav "hidden lg:flex items-center min-w-0 overflow-x-auto"
   :list "flex items-center gap-1 list-none m-0 p-0"
   :link tw-topbar-link
   :actions "ml-auto flex items-center gap-2 shrink-0"})

(defmethod style/resolve-skin [:tailwind-md3 :nav-drawer]
  [_ _ _]
  {:dialog (str "fixed inset-y-0 left-0 right-auto m-0 p-0 h-dvh w-72 "
                "max-w-[85dvw] max-h-none border-0 border-r "
                "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)] "
                "text-[var(--cc-text-primary)] backdrop:bg-black/45 "
                "open:flex open:flex-col")
   :panel "flex flex-col h-full w-full"
   :header (str "flex items-center justify-between px-4 py-3 border-b "
                "border-[var(--cc-border-subtle)]")
   :brand "font-bold text-[var(--cc-text-accent)]"
   :close-btn tw-icon-btn
   :nav "flex-1 overflow-y-auto p-3"
   :list "flex flex-col gap-1 list-none m-0 p-0"
   :link tw-sidebar-link
   :footer "p-3 border-t border-[var(--cc-border-subtle)]"})

(defmethod style/resolve-skin [:tailwind-md3 :dialog]
  [_ _ _]
  {:dialog (str "m-auto w-[min(32rem,calc(100dvw-2rem))] "
                "max-h-[calc(100dvh-2rem)] p-0 rounded-2xl border "
                "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)] "
                "text-[var(--cc-text-primary)] backdrop:bg-black/45 "
                "open:flex open:flex-col")
   :header (str "flex items-center justify-between gap-3 px-5 py-4 border-b "
                "border-[var(--cc-border-subtle)]")
   :title "m-0 text-lg font-bold text-[var(--cc-text-accent)]"
   :close-btn tw-icon-btn
   :description "m-0 px-5 pt-3 text-sm text-[var(--cc-text-secondary)]"
   :body "px-5 py-4 overflow-y-auto"
   :footer (str "flex items-center justify-end gap-2 px-5 py-3 border-t "
                "border-[var(--cc-border-subtle)]")})
