(ns cljs-components.style.tailwind-md3-layout
  "Static Tailwind v4 literal slot definitions for layout layout & nav."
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

(defmethod style/resolve-skin [:tailwind-md3 :divider]
  [_ _ {:keys [orientation]}]
  {:root (if (= :vertical orientation)
           "w-px self-stretch bg-[var(--cc-border-subtle)]"
           "m-0 border-0 border-t border-[var(--cc-border-subtle)]")})

(defmethod style/resolve-skin [:tailwind-md3 :skip-link]
  [_ _ _]
  {:root (str "sr-only focus:not-sr-only focus:fixed focus:top-2 "
              "focus:left-2 focus:z-50 focus:rounded-full focus:px-4 "
              "focus:py-2 focus:text-sm focus:font-medium "
              "focus:bg-[var(--cc-primary)] "
              "focus:text-[var(--cc-on-primary)]")})

(def ^:private split-ratio-cls
  {:1-1 "lg:w-1/2"
   :1-2 "lg:data-[side=left]:w-1/3 lg:data-[side=right]:w-2/3"
   :2-1 "lg:data-[side=left]:w-2/3 lg:data-[side=right]:w-1/3"
   :1-3 "lg:data-[side=left]:w-1/4 lg:data-[side=right]:w-3/4"})

(defn- tw-split-pane
  [{:split/keys [ratio desktop-mode resizable?]}]
  (let [split? (= :split (or desktop-mode :split))
        r-cls (if (and split? (not resizable?))
                (get split-ratio-cls (or ratio :1-2)
                     (:1-2 split-ratio-cls))
                "")
        sep-cls (when-not resizable?
                  "lg:data-[desktop-mode=split]:data-[side=left]:border-r")]
    (style/join-classes
     "min-h-0 overflow-auto p-4"
     "data-[mobile-active=false]:hidden"
     "lg:data-[mobile-active=false]:block"
     "lg:data-[desktop-mode=left]:data-[side=right]:hidden"
     "lg:data-[desktop-mode=right]:data-[side=left]:hidden"
     "lg:data-[desktop-mode=left]:data-[side=left]:w-full"
     "lg:data-[desktop-mode=right]:data-[side=right]:w-full"
     sep-cls
     "lg:data-[side=left]:border-[var(--cc-border-subtle)]"
     r-cls)))

(def ^:private tw-split-handle
  (str "hidden lg:flex items-center justify-center w-2 shrink-0 "
       "cursor-col-resize touch-none select-none "
       "bg-transparent hover:bg-[var(--cc-state-hover)] "
       "focus-visible:outline-2 focus-visible:outline-offset-[-2px] "
       "focus-visible:outline-[var(--cc-focus-ring)] "
       "data-[desktop-mode=left]:hidden "
       "data-[desktop-mode=right]:hidden "
       "after:content-[''] after:h-8 after:w-0.5 after:rounded-full "
       "after:bg-[var(--cc-border)] "
       "hover:after:bg-[var(--cc-primary)]"))

(def ^:private tw-split-base-slots
  {:root (str "flex flex-col h-full w-full overflow-hidden "
              "rounded-2xl border border-[var(--cc-border-subtle)] "
              "bg-[var(--cc-bg-page)]")
   :mobile-bar (str "flex lg:hidden w-full gap-1 p-2 border-b "
                    "border-[var(--cc-border-subtle)] "
                    "bg-[var(--cc-surface)]")
   :mobile-tab (str "relative flex-1 rounded-full px-3 py-1.5 text-xs "
                    "font-medium cursor-pointer "
                    "text-[var(--cc-text-secondary)] "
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
   :handle tw-split-handle})

(defmethod style/resolve-skin [:tailwind-md3 :split-view]
  [_ _ state]
  (let [grid? (and (:split/resizable? state)
                   (= :split (or (:split/desktop-mode state) :split)))
        panes-cls (if grid?
                    (str "flex flex-col lg:grid "
                         "lg:grid-cols-[var(--cc-split-pct)_auto_1fr] "
                         "flex-1 min-h-0 overflow-hidden")
                    (:panes tw-split-base-slots))]
    (assoc tw-split-base-slots
           :panes panes-cls
           :pane (tw-split-pane state))))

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
       "aria-selected:after:border-[var(--cc-primary)] "
       "in-data-[orientation=vertical]:aria-selected:after:inset-y-0 "
       "in-data-[orientation=vertical]:aria-selected:after:left-auto "
       "in-data-[orientation=vertical]:aria-selected:after:right-0 "
       "in-data-[orientation=vertical]:aria-selected:after:border-b-0 "
       "in-data-[orientation=vertical]:aria-selected:after:border-r-[3px]"))

(def ^:private tw-tabs-slots
  {:root (str "flex flex-col w-full "
              "data-[orientation=vertical]:flex-row "
              "data-[orientation=vertical]:gap-4")
   :tablist (str "flex flex-nowrap gap-1 overflow-x-auto border-b "
                 "border-[var(--cc-border-subtle)] "
                 "in-data-[orientation=vertical]:flex-col "
                 "in-data-[orientation=vertical]:border-b-0 "
                 "in-data-[orientation=vertical]:border-r "
                 "in-data-[orientation=vertical]:pr-2")
   :tab-wrap "inline-flex items-center gap-0.5 flex-none"
   :tab tw-tab-link
   :close-btn (str "inline-flex h-5 w-5 items-center justify-center "
                   "rounded-full text-xs text-[var(--cc-text-secondary)] "
                   "hover:bg-[var(--cc-state-hover)] cursor-pointer")
   :add-btn (str "ml-1 inline-flex h-7 w-7 flex-none items-center "
                 "justify-center self-center rounded-full border text-sm "
                 "border-[var(--cc-border-subtle)] "
                 "text-[var(--cc-text-secondary)] "
                 "hover:bg-[var(--cc-state-hover)] cursor-pointer")
   :panel "flex-1 min-w-0 outline-offset-[-2px]"
   :panel-body (str "rounded-b-2xl border border-t-0 p-4 "
                    "border-[var(--cc-border-subtle)] "
                    "bg-[var(--cc-surface)] "
                    "in-data-[orientation=vertical]:rounded-2xl "
                    "in-data-[orientation=vertical]:border-t")})

(defmethod style/resolve-skin [:tailwind-md3 :tabs]
  [_ _ _]
  tw-tabs-slots)

(def ^:private tw-badge-pill
  (str "shrink-0 rounded-full border px-2 py-0.5 text-[11px] font-semibold "
       "border-[var(--cc-border-subtle)] text-[var(--cc-text-secondary)]"))

(def ^:private tw-nav-tab-link
  (str "relative flex-none inline-flex items-center gap-1.5 px-3.5 py-2.5 "
       "text-sm font-medium whitespace-nowrap no-underline cursor-pointer "
       "text-[var(--cc-text-secondary)] hover:text-[var(--cc-text-primary)] "
       "hover:bg-[var(--cc-state-hover)] "
       "disabled:opacity-45 disabled:cursor-not-allowed "
       "aria-disabled:opacity-45 aria-disabled:cursor-not-allowed "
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
   :link tw-nav-tab-link
   :label "truncate"
   :badge tw-badge-pill})

(def ^:private tw-sidebar-link
  (str "relative flex items-center justify-between gap-2 w-full rounded-xl "
       "px-3 py-2 text-left text-sm no-underline cursor-pointer "
       "text-[var(--cc-text-primary)] hover:bg-[var(--cc-state-hover)] "
       "disabled:opacity-45 disabled:cursor-not-allowed "
       "aria-disabled:opacity-45 aria-disabled:cursor-not-allowed "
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
   :icon "shrink-0 inline-flex items-center"
   :label "truncate flex-1"
   :badge tw-badge-pill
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
       "disabled:opacity-45 disabled:cursor-not-allowed "
       "aria-disabled:opacity-45 aria-disabled:cursor-not-allowed "
       "aria-[current=page]:bg-[var(--cc-surface-high)] "
       "aria-[current=page]:text-[var(--cc-text-accent)] "
       "aria-[current=page]:font-semibold"))

(defmethod style/resolve-skin [:tailwind-md3 :top-bar]
  [_ _ _]
  {:root (str "flex items-center gap-3 min-h-14 px-4 border-b "
              "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)]")
   :menu-btn tw-icon-btn
   :brand (str "font-bold tracking-tight whitespace-nowrap "
               "text-[var(--cc-text-accent)]")
   :nav "hidden lg:flex items-center min-w-0 overflow-x-auto"
   :list "flex items-center gap-1 list-none m-0 p-0"
   :link tw-topbar-link
   :icon "shrink-0 inline-flex items-center"
   :label "truncate"
   :badge tw-badge-pill
   :actions "ml-auto flex items-center gap-2 shrink-0"})

(def ^:private tw-drawer-dialog
  (str "fixed inset-y-0 left-0 right-auto m-0 p-0 h-dvh w-72 "
       "max-w-[85dvw] max-h-none border-0 border-r "
       "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)] "
       "text-[var(--cc-text-primary)] backdrop:bg-black/45 "
       "open:flex open:flex-col"))

(def ^:private tw-drawer-toggle
  (str "inline-flex h-7 w-7 shrink-0 items-center justify-center "
       "rounded-lg border-0 bg-transparent cursor-pointer "
       "text-[var(--cc-text-secondary)] hover:bg-[var(--cc-state-hover)] "
       "hover:text-[var(--cc-text-primary)]"))

(defmethod style/resolve-skin [:tailwind-md3 :nav-drawer]
  [_ _ _]
  {:dialog tw-drawer-dialog
   :panel "flex flex-col h-full w-full"
   :header (str "flex items-center justify-between px-4 py-3 border-b "
                "border-[var(--cc-border-subtle)]")
   :brand "font-bold text-[var(--cc-text-accent)]"
   :close-btn tw-icon-btn
   :nav "flex-1 overflow-y-auto p-3"
   :list "flex flex-col gap-1 list-none m-0 p-0"
   :item "flex items-center gap-1"
   :toggle tw-drawer-toggle
   :group (str "flex flex-col gap-1 list-none m-0 mt-1 p-0 pl-3 ml-3 "
               "border-l border-[var(--cc-border-subtle)]")
   :link tw-sidebar-link
   :icon "shrink-0 inline-flex items-center"
   :label "truncate flex-1"
   :badge tw-badge-pill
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

(defmethod style/resolve-skin [:tailwind-md3 :disclosure]
  [_ _ _]
  {:root "flex flex-col gap-2"
   :trigger (str "inline-flex items-center gap-1.5 self-start rounded-full "
                 "border px-3 py-1 text-xs font-medium cursor-pointer "
                 "border-[var(--cc-border-subtle)] "
                 "text-[var(--cc-text-primary)] "
                 "hover:bg-[var(--cc-state-hover)]")
   :icon "text-[10px] leading-none"
   :panel (str "rounded-xl border p-3 border-[var(--cc-border-subtle)] "
               "bg-[var(--cc-surface)] text-sm")})

(defmethod style/resolve-skin [:tailwind-md3 :theme-switcher]
  [_ _ _]
  {:root (str "inline-flex items-center gap-1.5 px-2 py-1 rounded-full "
              "border border-[var(--cc-border-subtle)] "
              "bg-[var(--cc-surface)]")
   :group "hidden xl:inline-flex items-center gap-1"
   :pill (str "rounded-full px-2.5 py-1 text-xs font-medium cursor-pointer "
              "text-[var(--cc-text-secondary)] "
              "hover:bg-[var(--cc-state-hover)] "
              "aria-pressed:bg-[var(--cc-primary)] "
              "aria-pressed:text-[var(--cc-on-primary)]")
   :select (str "rounded-full border px-2.5 py-1 text-xs font-medium "
                "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)] "
                "text-[var(--cc-text-primary)] cursor-pointer")})
