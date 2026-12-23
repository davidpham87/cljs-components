(ns cljs-components.storybook.p1-widgets
  "Storybook showcases for Wave 6 P1 command, date-picker, tree, stepper."
  (:require [cljs-components.storybook.bridge :as bridge]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.button :as btn-ui]
            [cljs-components.ui.command :as cmd-ui]
            [cljs-components.ui.date-picker :as dp-ui]
            [cljs-components.ui.sheet :as sheet-ui]
            [cljs-components.ui.stepper :as stp-ui]
            [cljs-components.ui.tree :as tree-ui]
            [clojure.string :as str]
            [reagent.core :as r]))

(def ^:private all-skins [:tailwind-md3 :semantic-css :unstyled])
(def ^:private sheet-sides [:start :end :top :bottom])

(def ^:private command-items
  [{:item/id :new-file :item/label "New File" :item/group "Files"
    :item/keywords ["create" "doc"] :item/shortcut "Ctrl+N"}
   {:item/id :open-settings :item/label "Open Settings"
    :item/group "Files" :item/keywords ["prefs" "config"]
    :item/shortcut "Ctrl+,"}
   {:item/id :toggle-theme :item/label "Toggle Dark Mode"
    :item/group "Appearance" :item/keywords ["theme" "light"]}
   {:item/id :run-tests :item/label "Run Test Suite"
    :item/group "Actions" :item/keywords ["pbt" "verify"]
    :item/shortcut "Ctrl+T"}
   {:item/id :deploy :item/label "Deploy (disabled)"
    :item/group "Actions" :item/disabled? true}])

(def ^:private tree-nodes
  [{:node/id :src :node/label "src" :node/icon "D"
    :node/children
    [{:node/id :headless :node/label "headless" :node/icon "D"
      :node/children
      [{:node/id :tree-cljc :node/label "tree.cljc" :node/icon "F"}
       {:node/id :command-cljc :node/label "command.cljc" :node/icon "F"}]}
     {:node/id :ui :node/label "ui" :node/icon "D"
      :node/children
      [{:node/id :sheet-cljs :node/label "sheet.cljs" :node/icon "F"}
       {:node/id :locked-file :node/label "legacy.cljs (disabled)"
        :node/icon "F" :node/disabled? true}]}]}
   {:node/id :readme :node/label "README.md" :node/icon "F"}])

(def ^:private wizard-steps
  [{:step/id :account :step/label "Account"
    :step/description "Workspace identity"}
   {:step/id :schema :step/label "Schema"
    :step/description "Malli open maps"}
   {:step/id :verify :step/label "Verify"
    :step/description "PBT & browser tests"}
   {:step/id :release :step/label "Release"
    :step/description "Publish catalog"}])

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

(defn- append-cmd-log!
  [log id item]
  (let [entry (str (name id) " (" (:item/label item) ")")]
    (swap! log #(vec (take-last 5 (conj % entry))))))

(defn- command-palette-view
  [{:keys [skin]}]
  (r/with-let [open? (r/atom false)
               log (r/atom [])]
    (let [sk (or skin :tailwind-md3)]
      [vstack 12
       [lbl "Command palette (button trigger or Ctrl/Cmd+K hotkey)"]
       [hrow
        [btn-ui/button {:skin sk :variant :primary :size :sm
                        :on-click #(reset! open? true)}
         "Open Command Palette (Mod+K)"]
        [readout "State" (if @open? "open" "closed")]]
       [readout "Action log"
        (if (seq @log) (str/join " | " @log) "(none yet)")]
       [cmd-ui/command-palette
        {:command/id "sb-p1-cmd" :skin sk :command/open? @open?
         :command/hotkey? true :command/items command-items
         :command/recent-ids [:run-tests]
         :on-open-change #(reset! open? %)
         :on-select #(append-cmd-log! log %1 %2)}]])))

(defn- dp-inline-block
  [sk range-val]
  [vstack 8
   [lbl "Inline range calendar (:week-start :mon, leap-year Feb 2028)"]
   [dp-ui/date-picker
    {:date-picker/id "sb-p1-dp-inline" :skin sk
     :date-picker/inline? true :date-picker/mode :range
     :date-picker/week-start :mon
     :date-picker/min "2028-02-01" :date-picker/max "2028-03-31"
     :date-picker/default-focus "2028-02-29"
     :date-picker/value @range-val
     :on-change #(reset! range-val %)}]
   [readout "Range value" (pr-str @range-val)]])

(defn- dp-popover-block
  [sk single-val]
  [vstack 8
   [lbl "Popover trigger (:mode :single, :week-start :sun)"]
   [dp-ui/date-picker
    {:date-picker/id "sb-p1-dp-pop" :skin sk
     :date-picker/mode :single :date-picker/week-start :sun
     :date-picker/placeholder "Pick release date"
     :date-picker/value @single-val
     :on-change #(reset! single-val %)}]
   [readout "Selected date" (pr-str @single-val)]])

(defn- date-picker-view
  [{:keys [skin]}]
  (r/with-let [range-val (r/atom {:start "2028-02-26" :end "2028-02-29"})
               single-val (r/atom "2026-12-23")]
    (let [sk (or skin :tailwind-md3)]
      [:div {:style {:display "grid" :gap "20px"
                     :gridTemplateColumns
                     "repeat(auto-fit, minmax(260px, 1fr))"}}
       [dp-inline-block sk range-val]
       [dp-popover-block sk single-val]])))

(defn- tree-view-demo
  [{:keys [skin]}]
  (r/with-let [selected (r/atom nil)]
    (let [sk (or skin :tailwind-md3)]
      [vstack 12
       [lbl "Hierarchical tree-view (ArrowUp/Down/Left/Right, Home/End, *)"]
       [tree-ui/tree-view
        {:tree/id "sb-p1-tree" :skin sk :tree/nodes tree-nodes
         :tree/default-expanded #{:src :headless}
         :tree/default-selected #{:tree-cljc}
         :on-select #(reset! selected %)}]
       [readout "Last selected" (pr-str @selected)]])))

(defn- stepper-jump-row
  [sk idx-atom]
  [hrow
   (for [i (range (count wizard-steps))]
     ^{:key i}
     [btn-ui/button {:skin sk :size :xs :variant :tonal
                     :on-click #(reset! idx-atom i)}
      (str "Jump " (inc i))])])

(defn- stepper-nonlinear-block
  [sk free-idx]
  [vstack 8
   [lbl "Non-linear stepper with error status & direct jump"]
   [stp-ui/stepper
    {:stepper/id "sb-p1-stp-free" :skin sk :stepper/linear? false
     :stepper/show-actions? true :stepper/steps wizard-steps
     :stepper/completed-ids #{:account} :stepper/error-ids #{:verify}
     :stepper/current-idx @free-idx :on-change #(reset! free-idx %)}]
   [stepper-jump-row sk free-idx]])

(defn- stepper-view
  [{:keys [skin]}]
  (r/with-let [lin-idx (r/atom 1)
               free-idx (r/atom 0)]
    (let [sk (or skin :tailwind-md3)]
      [vstack 20
       [lbl "Linear wizard (:stepper/linear? true, Prev/Next buttons)"]
       [stp-ui/stepper
        {:stepper/id "sb-p1-stp-lin" :skin sk :stepper/linear? true
         :stepper/show-actions? true :stepper/steps wizard-steps
         :stepper/current-idx @lin-idx :on-change #(reset! lin-idx %)}]
       [readout "Linear step" (inc @lin-idx)]
       [stepper-nonlinear-block sk free-idx]])))

(defn- sheet-instance
  [sk side open-side rv-atom]
  ^{:key (name side)}
  [sheet-ui/sheet
   {:sheet/id (str "sb-p1-sheet-" (name side)) :skin sk
    :sheet/side side :sheet/open? (= @open-side side)
    :sheet/title (str "Drawer :" (name side))
    :sheet/description "Native <dialog> sheet with light-dismiss & Esc."
    :sheet/footer [btn-ui/button {:skin sk :variant :primary :size :sm
                                  :on-click #(do (reset! rv-atom
                                                         (str "saved-"
                                                              (name side)))
                                                 (reset! open-side nil))}
                   "Save & close"]
    :on-close #(do (reset! rv-atom (if (seq %) % "dismissed"))
                   (reset! open-side nil))}
   [:p {:style {:fontSize "13px" :margin "0"}}
    (str "Sliding from edge :" (name side) ".")]])

(defn- sheet-view
  [{:keys [skin]}]
  (r/with-let [open-side (r/atom nil)
               rv-atom (r/atom "(none)")]
    (let [sk (or skin :tailwind-md3)]
      [vstack 14
       [lbl "Native <dialog> drawer sheets (:start, :end, :top, :bottom)"]
       [hrow
        (for [side sheet-sides]
          ^{:key (name side)}
          [btn-ui/button {:skin sk :variant :tonal :size :sm
                          :on-click #(reset! open-side side)}
           (str "Open :" (name side))])]
       [readout "Last close result" @rv-atom]
       (for [side sheet-sides]
         (sheet-instance sk side open-side rv-atom))])))

(defn- p1-widgets-parity-card
  [sk]
  (let [s (name sk)]
    [vstack 12
     [lbl (str ":" s)]
     [dp-ui/date-picker {:date-picker/id (str "sb-p1w-dp-" s) :skin sk
                         :date-picker/inline? true
                         :date-picker/default-focus "2026-12-01"
                         :date-picker/value "2026-12-23"}]
     [tree-ui/tree-view {:tree/id (str "sb-p1w-tree-" s) :skin sk
                         :tree/nodes (take 2 tree-nodes)
                         :tree/default-expanded #{:src}
                         :tree/default-selected #{:readme}}]
     [stp-ui/stepper {:stepper/id (str "sb-p1w-stp-" s) :skin sk
                      :stepper/steps (take 3 wizard-steps)
                      :stepper/default-idx 1}]]))

(defn- p1-widgets-parity-view
  [_]
  [:div {:style {:display "grid" :gap "16px"
                 :gridTemplateColumns "repeat(auto-fit, minmax(260px, 1fr))"}}
   (for [sk all-skins]
     ^{:key (name sk)} [p1-widgets-parity-card sk])])

(def CommandPaletteStory (bridge/reagent->react command-palette-view))
(def DatePickerStory (bridge/reagent->react date-picker-view))
(def TreeViewStory (bridge/reagent->react tree-view-demo))
(def StepperStory (bridge/reagent->react stepper-view))
(def SheetStory (bridge/reagent->react sheet-view))
(def P1WidgetsSkinParityStory (bridge/reagent->react p1-widgets-parity-view))
