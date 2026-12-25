(ns cljs-components.style.tailwind-md3-forms-overlays
  "Static Tailwind v4 literal slot definitions for Forms & Overlays components."
  (:require [cljs-components.style.core :as style]))

;; Tailwind v4 Oxide requires complete static utility string literals.

(def ^:private tw-checkbox-slots
  {:root "flex flex-col gap-1"
   :control "relative inline-flex items-center gap-2 cursor-pointer"
   :input (str "peer h-4 w-4 shrink-0 appearance-none rounded border "
               "border-[var(--cc-border)] bg-[var(--cc-input-bg)] "
               "cursor-pointer checked:border-[var(--cc-primary)] "
               "checked:bg-[var(--cc-primary)] "
               "indeterminate:border-[var(--cc-primary)] "
               "indeterminate:bg-[var(--cc-primary)] "
               "disabled:opacity-55 disabled:cursor-not-allowed "
               "focus-visible:outline-2 focus-visible:outline-offset-2 "
               "focus-visible:outline-[var(--cc-focus-ring)]")
   :indicator (str "pointer-events-none absolute left-0 top-1/2 "
                   "-translate-y-1/2 flex h-4 w-4 items-center "
                   "justify-center text-[10px] font-bold leading-none "
                   "text-[var(--cc-on-primary)] "
                   "peer-checked:after:content-['✓'] "
                   "peer-indeterminate:after:content-['−']")
   :label (str "text-sm font-medium text-[var(--cc-text-primary)] "
               "cursor-pointer select-none "
               "peer-disabled:opacity-55 peer-disabled:cursor-not-allowed")
   :description "pl-6 text-xs text-[var(--cc-text-secondary)]"
   :helper "pl-6 text-xs text-[var(--cc-text-secondary)]"
   :error "pl-6 text-xs font-medium text-[var(--cc-danger)]"})

(defmethod style/resolve-skin [:tailwind-md3 :checkbox]
  [_ _ _]
  tw-checkbox-slots)

(defmethod style/resolve-skin [:tailwind-md3 :checkbox-group]
  [_ _ _]
  {:root (str "m-0 flex flex-col gap-2 rounded-2xl border p-3 "
              "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)]")
   :legend "px-1 text-xs font-semibold text-[var(--cc-text-primary)]"
   :items "flex flex-col gap-2"
   :helper "text-xs text-[var(--cc-text-secondary)]"
   :error "text-xs font-medium text-[var(--cc-danger)]"})

(def ^:private tw-radio-group-slots
  {:root (str "m-0 flex flex-col gap-2 rounded-2xl border p-3 "
              "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)]")
   :legend "px-1 text-xs font-semibold text-[var(--cc-text-primary)]"
   :items (str "flex flex-col gap-2 "
               "data-[orientation=horizontal]:flex-row "
               "data-[orientation=horizontal]:flex-wrap "
               "data-[orientation=horizontal]:gap-4")
   :option (str "relative grid grid-cols-[1rem_minmax(0,1fr)] "
                "items-center gap-x-2 gap-y-0.5 cursor-pointer")
   :input (str "peer col-start-1 row-start-1 h-4 w-4 shrink-0 "
               "appearance-none rounded-full border "
               "border-[var(--cc-border)] bg-[var(--cc-input-bg)] "
               "cursor-pointer checked:border-[var(--cc-primary)] "
               "disabled:opacity-55 disabled:cursor-not-allowed "
               "focus-visible:outline-2 focus-visible:outline-offset-2 "
               "focus-visible:outline-[var(--cc-focus-ring)]")
   :indicator (str "pointer-events-none col-start-1 row-start-1 "
                   "mx-auto h-2 w-2 rounded-full scale-0 transition-transform "
                   "bg-[var(--cc-primary)] peer-checked:scale-100")
   :label (str "col-start-2 row-start-1 text-sm font-medium cursor-pointer "
               "text-[var(--cc-text-primary)] select-none "
               "peer-disabled:opacity-55 peer-disabled:cursor-not-allowed")
   :description (str "col-start-2 row-start-2 text-xs "
                     "text-[var(--cc-text-secondary)]")
   :helper "text-xs text-[var(--cc-text-secondary)]"
   :error "text-xs font-medium text-[var(--cc-danger)]"})

(defmethod style/resolve-skin [:tailwind-md3 :radio-group]
  [_ _ _]
  tw-radio-group-slots)

(defmethod style/resolve-skin [:tailwind-md3 :switch]
  [_ _ _]
  {:root "inline-flex flex-wrap items-center gap-2.5"
   :control (str "group relative inline-flex h-6 w-11 shrink-0 items-center "
                 "rounded-full border border-[var(--cc-border)] p-0.5 "
                 "bg-[var(--cc-surface-high)] transition-colors "
                 "cursor-pointer aria-checked:border-[var(--cc-primary)] "
                 "aria-checked:bg-[var(--cc-primary)] "
                 "disabled:opacity-55 disabled:cursor-not-allowed "
                 "focus-visible:outline-2 focus-visible:outline-offset-2 "
                 "focus-visible:outline-[var(--cc-focus-ring)]")
   :thumb (str "pointer-events-none inline-block h-4.5 w-4.5 rounded-full "
               "bg-[var(--cc-text-secondary)] transition-transform "
               "group-aria-checked:translate-x-5 "
               "group-aria-checked:bg-[var(--cc-on-primary)]")
   :label (str "text-sm font-medium text-[var(--cc-text-primary)] "
               "cursor-pointer select-none")
   :description "basis-full pl-13 text-xs text-[var(--cc-text-secondary)]"})

(def ^:private tw-pg-btn
  (str "inline-flex min-w-8 h-8 items-center justify-center rounded-full "
       "border px-2.5 text-xs font-medium cursor-pointer transition-colors "
       "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)] "
       "text-[var(--cc-text-primary)] hover:bg-[var(--cc-state-hover)] "
       "disabled:opacity-45 disabled:cursor-not-allowed "
       "aria-[current=page]:border-[var(--cc-primary)] "
       "aria-[current=page]:bg-[var(--cc-primary)] "
       "aria-[current=page]:text-[var(--cc-on-primary)]"))

(defmethod style/resolve-skin [:tailwind-md3 :pagination]
  [_ _ _]
  {:root "flex flex-wrap items-center justify-between gap-3"
   :list "flex flex-wrap items-center gap-1 list-none m-0 p-0"
   :item "inline-flex items-center"
   :prev-btn tw-pg-btn
   :next-btn tw-pg-btn
   :page-btn tw-pg-btn
   :ellipsis "px-1.5 text-xs text-[var(--cc-text-secondary)] select-none"
   :summary "text-xs text-[var(--cc-text-secondary)]"})

(def ^:private tw-file-upload-slots
  {:root "flex flex-col gap-2 w-full"
   :dropzone (str "relative flex flex-col items-center justify-center gap-2 "
                  "rounded-2xl border border-dashed p-5 text-center "
                  "border-[var(--cc-border)] bg-[var(--cc-surface)] "
                  "transition-colors "
                  "data-[state=dragging]:border-[var(--cc-primary)] "
                  "data-[state=dragging]:bg-[var(--cc-info-bg)] "
                  "data-[state=invalid]:border-[var(--cc-danger)] "
                  "data-[state=invalid]:bg-[var(--cc-error-bg)]")
   :trigger (str "inline-flex items-center justify-center rounded-full border "
                 "px-4 py-1.5 text-sm font-medium cursor-pointer "
                 "border-[var(--cc-primary)] bg-[var(--cc-primary)] "
                 "text-[var(--cc-on-primary)] hover:opacity-90 "
                 "disabled:opacity-55 disabled:cursor-not-allowed")
   :input "sr-only"
   :hint "text-xs text-[var(--cc-text-secondary)]"
   :list "flex flex-col gap-1.5 list-none m-0 p-0"
   :item (str "flex items-center gap-2 rounded-xl border px-3 py-2 text-xs "
              "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)]")
   :item-name (str "min-w-0 flex-1 truncate font-medium "
                   "text-[var(--cc-text-primary)]")
   :item-size "shrink-0 font-mono text-[var(--cc-text-secondary)]"
   :remove-btn (str "shrink-0 rounded-full border px-2 py-0.5 text-xs "
                    "cursor-pointer border-[var(--cc-border-subtle)] "
                    "text-[var(--cc-text-secondary)] "
                    "hover:bg-[var(--cc-state-hover)] "
                    "disabled:opacity-55 disabled:cursor-not-allowed")
   :error "text-xs font-medium text-[var(--cc-danger)]"})

(defmethod style/resolve-skin [:tailwind-md3 :file-upload]
  [_ _ _]
  tw-file-upload-slots)

(def ^:private tw-popup-btn
  (str "inline-flex items-center justify-center gap-1.5 rounded-full border "
       "px-4 py-1.5 text-sm font-medium cursor-pointer transition-colors "
       "border-[var(--cc-border)] bg-[var(--cc-surface)] "
       "text-[var(--cc-text-primary)] hover:bg-[var(--cc-state-hover)] "
       "focus-visible:outline-2 focus-visible:outline-offset-2 "
       "focus-visible:outline-[var(--cc-focus-ring)]"))

(defmethod style/resolve-skin [:tailwind-md3 :popover]
  [_ _ _]
  {:root "relative inline-block"
   :trigger tw-popup-btn
   :content (str "z-50 max-w-sm rounded-2xl border p-4 shadow-lg "
                 "border-[var(--cc-border-subtle)] bg-[var(--cc-surface)] "
                 "text-sm text-[var(--cc-text-primary)]")
   :close-btn (str "float-right ml-2 inline-flex h-6 w-6 items-center "
                   "justify-center rounded-full text-sm cursor-pointer "
                   "text-[var(--cc-text-secondary)] "
                   "hover:bg-[var(--cc-state-hover)]")})

(defmethod style/resolve-skin [:tailwind-md3 :dropdown-menu]
  [_ _ _]
  {:root "relative inline-block"
   :trigger tw-popup-btn
   :menu (str "absolute left-0 top-full z-50 mt-1.5 min-w-44 rounded-2xl "
              "border p-1.5 shadow-lg border-[var(--cc-border-subtle)] "
              "bg-[var(--cc-surface)] text-[var(--cc-text-primary)] "
              "focus:outline-none")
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

(def ^:private tw-tooltip-content
  (str "pointer-events-auto absolute bottom-full left-1/2 z-50 mb-1.5 "
       "-translate-x-1/2 whitespace-nowrap rounded-lg px-2.5 py-1 "
       "text-xs font-medium shadow-md "
       "bg-[var(--cc-text-primary)] text-[var(--cc-bg-page)] "
       "data-[placement=bottom]:top-full "
       "data-[placement=bottom]:bottom-auto "
       "data-[placement=bottom]:mt-1.5 "
       "data-[placement=bottom]:mb-0 "
       "data-[placement=start]:right-full "
       "data-[placement=start]:left-auto "
       "data-[placement=start]:top-1/2 "
       "data-[placement=start]:bottom-auto "
       "data-[placement=start]:-translate-y-1/2 "
       "data-[placement=start]:translate-x-0 "
       "data-[placement=start]:mr-1.5 "
       "data-[placement=start]:mb-0 "
       "data-[placement=end]:left-full "
       "data-[placement=end]:top-1/2 "
       "data-[placement=end]:bottom-auto "
       "data-[placement=end]:-translate-y-1/2 "
       "data-[placement=end]:translate-x-0 "
       "data-[placement=end]:ml-1.5 "
       "data-[placement=end]:mb-0"))

(defmethod style/resolve-skin [:tailwind-md3 :tooltip]
  [_ _ _]
  {:root "relative inline-flex"
   :trigger "inline-flex items-center"
   :content tw-tooltip-content})

(defmethod style/resolve-skin [:tailwind-md3 :toast-viewport]
  [_ _ _]
  {:root (str "fixed bottom-4 right-4 z-50 flex flex-col gap-2 "
              "w-[min(24rem,calc(100vw-2rem))] pointer-events-none")})

(def ^:private tw-toast-tones
  {:info "border-[var(--cc-info)] bg-[var(--cc-info-bg)]"
   :success "border-[var(--cc-success)] bg-[var(--cc-success-bg)]"
   :warning "border-[var(--cc-warning)] bg-[var(--cc-warning-bg)]"
   :danger "border-[var(--cc-danger)] bg-[var(--cc-error-bg)]"})

(defmethod style/resolve-skin [:tailwind-md3 :toast-item]
  [_ _ item]
  (let [tone (get tw-toast-tones (:toast/tone item) (:info tw-toast-tones))]
    {:root (style/join-classes
            "pointer-events-auto flex items-start justify-between gap-3"
            "rounded-2xl border p-3.5 shadow-lg text-[var(--cc-text-primary)]"
            tone)
     :content "min-w-0 flex-1 flex flex-col gap-0.5"
     :title "text-sm font-semibold"
     :description "text-xs text-[var(--cc-text-secondary)]"
     :actions "flex shrink-0 items-center gap-1.5"
     :action-btn (str "rounded-full border px-2.5 py-0.5 text-xs font-semibold "
                      "cursor-pointer border-[var(--cc-border)] "
                      "hover:bg-[var(--cc-state-hover)]")
     :close-btn (str "inline-flex h-6 w-6 items-center justify-center "
                     "rounded-full text-sm cursor-pointer "
                     "text-[var(--cc-text-secondary)] "
                     "hover:bg-[var(--cc-state-hover)]")}))

(def ^:private tw-combobox-slots
  {:root "relative flex flex-col gap-1.5 w-full"
   :label "text-xs font-semibold tracking-wide text-[var(--cc-text-primary)]"
   :control (str "flex items-center gap-1 rounded-xl border px-2.5 py-1.5 "
                 "border-[var(--cc-border)] bg-[var(--cc-input-bg)] "
                 "focus-within:border-[var(--cc-primary)] "
                 "focus-within:outline-2 focus-within:outline-offset-1 "
                 "focus-within:outline-[var(--cc-focus-ring)]")
   :input (str "min-w-0 flex-1 bg-transparent text-sm outline-none "
               "text-[var(--cc-text-primary)] "
               "disabled:opacity-55 disabled:cursor-not-allowed")
   :clear-btn (str "inline-flex h-6 w-6 shrink-0 items-center justify-center "
                   "rounded-full text-xs cursor-pointer "
                   "text-[var(--cc-text-secondary)] "
                   "hover:bg-[var(--cc-state-hover)]")
   :toggle-btn (str "inline-flex h-6 w-6 shrink-0 items-center justify-center "
                    "rounded-full text-xs cursor-pointer "
                    "text-[var(--cc-text-secondary)] "
                    "hover:bg-[var(--cc-state-hover)] "
                    "disabled:opacity-45 disabled:cursor-not-allowed")
   :listbox (str "absolute left-0 right-0 top-full z-50 mt-1 max-h-60 "
                 "overflow-auto rounded-2xl border p-1 shadow-lg list-none "
                 "m-0 border-[var(--cc-border-subtle)] bg-[var(--cc-surface)]")
   :option (str "rounded-xl px-3 py-1.5 text-sm cursor-pointer select-none "
                "text-[var(--cc-text-primary)] "
                "hover:bg-[var(--cc-state-hover)] "
                "data-[state=active]:bg-[var(--cc-surface-high)] "
                "data-[state=active]:text-[var(--cc-text-accent)] "
                "data-[state=selected]:font-semibold "
                "data-[state=disabled]:opacity-45 "
                "data-[state=disabled]:cursor-not-allowed")
   :empty "px-3 py-2 text-xs text-[var(--cc-text-secondary)]"
   :error "text-xs font-medium text-[var(--cc-danger)]"})

(defmethod style/resolve-skin [:tailwind-md3 :combobox]
  [_ _ _]
  tw-combobox-slots)
