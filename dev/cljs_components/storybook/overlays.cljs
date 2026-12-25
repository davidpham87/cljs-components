(ns cljs-components.storybook.overlays
  "Storybook showcases for overlays, menus, toast, combobox, and upgrades."
  (:require [cljs-components.rf.toast :as rf-toast]
            [cljs-components.storybook.bridge :as bridge]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.button :as btn-ui]
            [cljs-components.ui.code-view :as code-view]
            [cljs-components.ui.combobox :as combo-ui]
            [cljs-components.ui.dialog :as dlg-ui]
            [cljs-components.ui.menu :as menu-ui]
            [cljs-components.ui.popover :as pop-ui]
            [cljs-components.ui.tabs :as tabs-ui]
            [cljs-components.ui.toast :as toast-ui]
            [cljs-components.ui.tooltip :as tip-ui]
            [clojure.string :as str]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(def ^:private all-skins [:tailwind-md3 :semantic-css :unstyled])
(def ^:private placements [:bottom :top :start :end])

(def ^:private menu-items
  [{:item/id :new :item/label "New file" :item/shortcut "Ctrl+N"}
   {:item/id :save :item/label "Save" :item/shortcut "Ctrl+S"}
   {:item/id :sep-1 :item/kind :separator}
   {:item/id :export :item/label "Export EDN" :item/shortcut "Ctrl+E"}
   {:item/id :archive :item/label "Archive (disabled)" :item/disabled? true}
   {:item/id :sep-2 :item/kind :separator}
   {:item/id :delete :item/label "Delete" :item/shortcut "Del"}])

(def ^:private lang-options
  [{:option/value :clj :option/label "Clojure"}
   {:option/value :cljs :option/label "ClojureScript"}
   {:option/value :bb :option/label "Babashka"}
   {:option/value :python :option/label "Python (deprecated)"
    :option/disabled? true}
   {:option/value :rust :option/label "Rust"}
   {:option/value :zig :option/label "Zig"}])

(def ^:private initial-tabs
  [{:tab/id :overview :tab/label "Overview"
    :tab/content "Closable and addable APG tabs with keyboard navigation."}
   {:tab/id :metrics :tab/label "Metrics"
    :tab/content "P95 latency: 14 ms | Errors: 0.0%"}
   {:tab/id :logs :tab/label "Logs"
    :tab/content "shadow-cljs build completed with 0 warnings."}])

(def ^:private sample-yaml
  (str "# Service config\nname: cljs-components\nstrict: true\n"
       "retries: 3\nskin: \"tailwind-md3\""))

(def ^:private sample-html
  (str "<!-- Accessible landmark -->\n"
       "<section class=\"panel\" data-state=\"open\">\n"
       "  <h2>Status</h2>\n</section>"))

(def ^:private sample-md
  "# Release Notes\nUse **open maps** and `resolve-skin` with [docs](/docs).")

(def ^:private sample-latex
  (str "% Entropy bound\n\\begin{equation}\n"
       "  H(X) = -\\sum_{i} p_i \\log p_i\n\\end{equation}"))

(def ^:private sample-edn-special
  "{:pos-inf ##Inf\n :neg-inf ##-Inf\n :missing ##NaN\n :ok true}")

(def ^:private seed-toasts
  [{:toast/id "seed-info" :toast/tone :info :toast/title "Synced"
    :toast/description "Component catalog loaded." :toast/duration-ms nil}
   {:toast/id "seed-undo" :toast/tone :success :toast/title "Archived draft"
    :toast/description "Moved to archive folder."
    :toast/action-label "Undo" :toast/duration-ms nil}])

(defn- vstack
  [gap & children]
  (into [:div {:style {:display "flex" :flexDirection "column"
                       :gap (str gap "px")}}]
        children))

(defn- hrow
  [& children]
  (into [:div {:style {:display "flex" :flexWrap "wrap"
                       :gap "10px" :alignItems "center"}}]
        children))

(defn- lbl
  [text]
  [:div {:style {:fontSize "11px" :fontWeight "700" :opacity "0.75"
                 :textTransform "uppercase" :letterSpacing "0.04em"}}
   text])

(defn- readout
  [label val]
  [:div {:style {:fontSize "12px" :fontFamily "monospace" :opacity "0.85"}}
   (str label ": " val)])

(defn- popover-item
  [sk pl log!]
  ^{:key (name pl)}
  [pop-ui/popover
   {:popover/id (str "sb-pop-" (name pl)) :popover/placement pl
    :popover/trigger (str "Open :" (name pl))
    :popover/aria-label (str "Popover " (name pl)) :skin sk
    :on-open-change #(log! (str (name pl) "=" %))}
   [:div {:style {:fontSize "12px" :padding "4px 0"}}
    (str "Placement :" (name pl) ". Press Esc to close & restore focus.")]])

(defn- popover-view
  [{:keys [skin]}]
  (r/with-let [events (r/atom [])]
    (let [sk (or skin :tailwind-md3)
          log! #(swap! events (fn [xs] (vec (take-last 4 (conj xs %)))))]
      [vstack 14
       [lbl "Placement variants (:bottom, :top, :start, :end) + Escape"]
       (into [hrow] (map #(popover-item sk % log!) placements))
       [lbl "Manual dismiss (:popover/light-dismiss? false)"]
       [pop-ui/popover {:popover/id "sb-pop-manual" :popover/placement :bottom
                        :popover/light-dismiss? false
                        :popover/trigger "Manual popover" :skin sk}
        [:div {:style {:fontSize "12px" :padding "4px 0"}}
         "Outside clicks stay open; use Close button or Escape."]]
       [readout "Toggle log"
        (if (seq @events) (str/join ", " @events) "(click a trigger)")]])))

(defn- append-menu-log!
  [log id item]
  (let [entry (str (name id) " (" (:item/label item) ")")]
    (swap! log #(vec (take-last 5 (conj % entry))))))

(defn- dropdown-menu-view
  [{:keys [skin]}]
  (r/with-let [log (r/atom [])]
    (let [sk (or skin :tailwind-md3)]
      [vstack 12
       [lbl "Separators, shortcuts, disabled item, and typeahead"]
       [menu-ui/dropdown-menu
        {:menu/id "sb-menu-actions" :skin sk :menu/trigger "Actions Menu"
         :menu/items menu-items :on-select #(append-menu-log! log %1 %2)}]
       [:div {:style {:fontSize "12px" :opacity "0.75"}}
        "Keyboard: ArrowDown/Up opens; type letters (e.g. 'e') for typeahead."]
       [readout "Action log"
        (if (seq @log) (str/join " | " @log) "(no selection yet)")]])))

(defn- tooltip-item
  [sk pl]
  ^{:key (name pl)}
  [tip-ui/tooltip
   {:tooltip/id (str "sb-tip-" (name pl)) :tooltip/placement pl
    :tooltip/open-delay-ms 120 :tooltip/close-delay-ms 150
    :tooltip/content (str "Helpful :" (name pl) " hint.") :skin sk}
   [btn-ui/button {:skin sk :variant :tonal :size :sm}
    (str "Hover :" (name pl))]])

(defn- tooltip-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [vstack 14
     [lbl "Hover/focus tooltip, Escape dismiss, WCAG 1.4.13 hoverable"]
     (into [hrow] (map #(tooltip-item sk %) placements))
     [lbl "Instant open (:open-delay-ms 0)"]
     [tip-ui/tooltip
      {:tooltip/id "sb-tip-instant" :tooltip/placement :bottom
       :tooltip/open-delay-ms 0 :tooltip/close-delay-ms 200
       :tooltip/content "Hover onto this text or press Escape to dismiss."
       :skin sk}
      [btn-ui/button {:skin sk :variant :primary :size :sm}
       "Instant WCAG tooltip"]]]))

(defn- push-toast!
  [counter tone title desc extra]
  (let [tid (str "sb-t-" (swap! counter inc))
        spec (merge {:toast/id tid :toast/tone tone
                     :toast/title title :toast/description desc}
                    extra)]
    (rf/dispatch [::rf-toast/push :sb-fo-toasts spec])))

(defn- toast-btn
  [sk counter [variant label tone title desc extra]]
  ^{:key label}
  [btn-ui/button {:skin sk :size :sm :variant variant
                  :on-click #(push-toast! counter tone title desc extra)}
   label])

(defn- toast-defs
  [last-action]
  (let [undo-fn (fn [id _]
                  (reset! last-action (str "Undid " id))
                  (rf/dispatch [::rf-toast/dismiss :sb-fo-toasts id]))]
    [[:info "Push info" :info "Info" "Indexing finished."
      {:toast/duration-ms 5000}]
     [:primary "Push success" :success "Saved" "Changes persisted."
      {:toast/duration-ms 5000}]
     [:tonal "Push warning" :warning "Quota" "85% storage used."
      {:toast/duration-ms 6000}]
     [:danger "Push danger" :danger "Failed" "Network timeout."
      {:toast/duration-ms nil}]
     [:default "Push undo" :info "Removed" "Click Undo to restore."
      {:toast/action-label "Undo" :toast/duration-ms 8000
       :toast/on-action undo-fn}]]))

(defn- toast-buttons
  [sk counter last-action]
  [hrow
   (for [d (toast-defs last-action)] (toast-btn sk counter d))
   [btn-ui/button {:skin sk :size :sm :variant :default
                   :on-click #(rf/dispatch [::rf-toast/clear :sb-fo-toasts])}
    "Clear all"]])

(defn- toast-view
  [{:keys [skin]}]
  (r/with-let [counter (r/atom 0)
               last-action (r/atom "(none)")]
    (let [sk (or skin :tailwind-md3)
          on-act (fn [tid _]
                   (reset! last-action (str "Action on " tid))
                   (rf/dispatch [::rf-toast/dismiss :sb-fo-toasts tid]))]
      [vstack 12
       [lbl "Dispatch toasts via ::rf-toast/push (FIFO bounded, max 4)"]
       [toast-buttons sk counter last-action]
       [readout "Last undo/action" @last-action]
       [toast-ui/toast-viewport
        {:rf/id :sb-fo-toasts :skin sk :toast/viewport-id "sb-fo-toast-vp"
         :toast/max-toasts 4 :toast/default-duration-ms 5000
         :toast/items seed-toasts :on-action on-act}]])))

(defn- combo-panel
  [sk id heading label placeholder mode val-atom]
  [vstack 8
   [lbl heading]
   [combo-ui/combobox
    {:combobox/id id :skin sk :combobox/label label
     :combobox/placeholder placeholder :combobox/selection-mode mode
     :combobox/clearable? true :combobox/options lang-options
     :combobox/value @val-atom :on-select #(reset! val-atom %)}]
   [readout (str (name mode) " selected") (pr-str @val-atom)]])

(defn- combobox-view
  [{:keys [skin]}]
  (r/with-let [strict-val (r/atom :cljs)
               free-val (r/atom "Custom draft")]
    (let [sk (or skin :tailwind-md3)]
      [:div {:style {:display "grid" :gap "16px"
                     :gridTemplateColumns
                     "repeat(auto-fit, minmax(260px, 1fr))"}}
       [combo-panel sk "sb-cb-strict"
        "Strict mode (filtered, disabled option, clearable)"
        "Runtime" "Filter runtimes..." :strict strict-val]
       [combo-panel sk "sb-cb-free"
        "Free-solo mode (IME-safe draft & arbitrary value)"
        "Tag" "Type or pick..." :free-solo free-val]])))

(defn- closable-tabs-demo
  [sk tabs-atom counter-atom]
  (let [close! #(swap! tabs-atom
                       (fn [xs] (vec (remove (fn [t] (= % (:tab/id t))) xs))))
        add! #(let [n (swap! counter-atom inc)]
                (swap! tabs-atom conj {:tab/id (keyword (str "tab-" n))
                                       :tab/label (str "New " n)
                                       :tab/content (str "Dynamic tab #" n)}))
        items (mapv #(assoc % :tab/on-close close!) @tabs-atom)]
    [vstack 8
     [lbl "Closable & addable tabs"]
     [tabs-ui/tabs {:tabs/id "sb-util-tabs" :skin sk
                    :tabs/items items :on-add add!}]
     [hrow
      [btn-ui/button {:skin sk :size :xs :variant :tonal
                      :on-click #(reset! tabs-atom initial-tabs)}
       "Restore initial tabs"]
      [readout "Open tabs" (count @tabs-atom)]]]))

(defn- syntax-dialects-grid
  [sk]
  (let [blocks [[":yaml" :yaml sample-yaml]
                [":html" :html sample-html]
                [":markdown" :markdown sample-md]
                [":latex" :latex sample-latex]
                [":edn (##Inf/##-Inf/##NaN)" :edn sample-edn-special]]]
    [:div {:style {:display "grid" :gap "12px"
                   :gridTemplateColumns
                   "repeat(auto-fit, minmax(240px, 1fr))"}}
     (for [[title fmt src] blocks]
       ^{:key title}
       [vstack 4
        [lbl title]
        [code-view/code-pre {:skin sk :code/format fmt
                             :code/text src :aria-label title}]])]))

(defn- confirm-dialog-demo
  [sk dlg-open? dlg-res]
  [vstack 8
   [lbl "confirm-dialog (role='alertdialog', safe Cancel focus)"]
   [hrow
    [btn-ui/button {:skin sk :variant :danger :size :sm
                    :on-click #(reset! dlg-open? true)}
     "Delete workspace..."]
    [readout "Result" @dlg-res]]
   [dlg-ui/confirm-dialog
    {:dialog/id "sb-util-confirm" :skin sk :dialog/open? @dlg-open?
     :dialog/title "Delete workspace?"
     :dialog/description "This removes local draft state only."
     :confirm/label "Delete" :confirm/tone :danger
     :cancel/label "Keep workspace"
     :on-confirm #(reset! dlg-res "confirmed")
     :on-cancel #(reset! dlg-res "cancelled")
     :on-close (fn [_] (reset! dlg-open? false))}]])

(defn- tab-and-syntax-upgrades-view
  [{:keys [skin]}]
  (r/with-let [dlg-open? (r/atom false)
               dlg-res (r/atom "(none)")
               tabs-atom (r/atom initial-tabs)
               counter-atom (r/atom 0)]
    (let [sk (or skin :tailwind-md3)]
      [vstack 18
       [confirm-dialog-demo sk dlg-open? dlg-res]
       [closable-tabs-demo sk tabs-atom counter-atom]
       [lbl "New code-view syntax dialects"]
       [syntax-dialects-grid sk]])))

(defn- overlay-parity-triggers
  [sk s]
  [hrow
   [pop-ui/popover {:popover/id (str "sb-op-pop-" s)
                    :popover/trigger "Popover" :skin sk} "Popover body"]
   [menu-ui/dropdown-menu {:menu/id (str "sb-op-menu-" s) :skin sk
                           :menu/trigger "Menu"
                           :menu/items (take 4 menu-items)}]
   [tip-ui/tooltip {:tooltip/id (str "sb-op-tip-" s)
                    :tooltip/content "Tooltip hint"
                    :tooltip/open-delay-ms 0 :skin sk}
    [btn-ui/button {:skin sk :size :xs :variant :tonal} "Tip"]]])

(defn- overlay-parity-card
  [sk]
  (let [s (name sk)]
    [vstack 10
     [lbl (str ":" s)]
     [overlay-parity-triggers sk s]
     [combo-ui/combobox {:combobox/id (str "sb-op-cb-" s) :skin sk
                         :combobox/label "Language"
                         :combobox/options lang-options
                         :combobox/default-value :clj}]
     [toast-ui/toast-item {:skin sk}
      {:toast/id (str "sb-op-t-" s) :toast/tone :success
       :toast/title "Saved" :toast/description "Skin parity toast preview."
       :toast/action-label "Undo" :toast/paused? false}]]))

(defn- overlays-parity-view
  [_]
  [:div {:style {:display "grid" :gap "16px"
                 :gridTemplateColumns "repeat(auto-fit, minmax(260px, 1fr))"}}
   (for [sk all-skins]
     ^{:key (name sk)} [overlay-parity-card sk])])

(def PopoverStory (bridge/reagent->react popover-view))
(def DropdownMenuStory (bridge/reagent->react dropdown-menu-view))
(def TooltipStory (bridge/reagent->react tooltip-view))
(def ToastStory (bridge/reagent->react toast-view))
(def ComboboxStory (bridge/reagent->react combobox-view))
(def TabAndSyntaxUpgradesStory
  (bridge/reagent->react tab-and-syntax-upgrades-view))
(def OverlaysSkinParityStory (bridge/reagent->react overlays-parity-view))
