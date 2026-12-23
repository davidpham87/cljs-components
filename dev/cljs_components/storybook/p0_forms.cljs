(ns cljs-components.storybook.p0-forms
  "Storybook showcases for Wave B P0 forms, pagination, upload, and gems."
  (:require [cljs-components.storybook.bridge :as bridge]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.button :as btn-ui]
            [cljs-components.ui.checkbox :as cb-ui]
            [cljs-components.ui.disclosure :as disc-ui]
            [cljs-components.ui.empty-state :as empty-ui]
            [cljs-components.ui.file-upload :as fu-ui]
            [cljs-components.ui.layout :as layout-ui]
            [cljs-components.ui.loading :as load-ui]
            [cljs-components.ui.pagination :as pg-ui]
            [cljs-components.ui.portal :as portal-ui]
            [cljs-components.ui.radio-group :as rg-ui]
            [cljs-components.ui.switch :as sw-ui]
            [cljs-components.ui.theme-switcher :as ts-ui]
            [clojure.string :as str]
            [reagent.core :as r]))

(def ^:private all-skins [:tailwind-md3 :semantic-css :unstyled])
(def ^:private spinner-tones
  [:default :primary :info :success :warning :danger])

(def ^:private channel-options
  [{:option/value :email :option/label "Email digest"
    :option/description "Weekly summary every Monday"}
   {:option/value :slack :option/label "Slack alerts"
    :option/description "Real-time build failures"}
   {:option/value :sms :option/label "SMS paging" :option/disabled? true
    :option/description "Enterprise plan required"}])

(def ^:private plan-options
  [{:option/value :starter :option/label "Starter"
    :option/description "Up to 3 projects"}
   {:option/value :pro :option/label "Pro"
    :option/description "Unlimited projects"}
   {:option/value :legacy :option/label "Legacy (disabled)"
    :option/disabled? true}])

(def ^:private release-options
  [{:option/value :stable :option/label "Stable"}
   {:option/value :beta :option/label "Beta"}
   {:option/value :nightly :option/label "Nightly" :option/disabled? true}])

(def ^:private seed-files
  [{:file/id "seed-1" :file/name "architecture.pdf"
    :file/size 428032 :file/type "application/pdf"}
   {:file/id "seed-2" :file/name "wireframe.png"
    :file/size 94208 :file/type "image/png"}])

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

(defn- cycle-tri-state
  [{:keys [checked? indet?]}]
  (cond
    indet? {:checked? true :indet? false}
    checked? {:checked? false :indet? false}
    :else {:checked? false :indet? true}))

(defn- cb-tri-row
  [sk tri-atom]
  (let [tri @tri-atom]
    [hrow
     [cb-ui/checkbox {:checkbox/id "sb-cb-tri" :skin sk
                      :checkbox/label "Tri-state select all"
                      :checkbox/checked? (:checked? tri)
                      :checkbox/indeterminate? (:indet? tri)
                      :on-change #(reset! tri-atom
                                          {:checked? % :indet? false})}]
     [btn-ui/button {:skin sk :size :xs :variant :tonal
                     :on-click #(swap! tri-atom cycle-tri-state)}
      "Cycle state"]]))

(defn- cb-group-block
  [sk grp-atom]
  [vstack 8
   [lbl "Checkbox group"]
   [cb-ui/checkbox-group
    {:checkbox-group/id "sb-cb-group" :skin sk
     :checkbox-group/legend "Notification channels"
     :checkbox-group/options channel-options
     :checkbox-group/values @grp-atom
     :checkbox-group/helper "Choose one or more channels"
     :on-change #(reset! grp-atom %)}]
   [readout "Selected channels" (pr-str @grp-atom)]])

(defn- checkboxes-panel
  [sk tri-atom grp-atom]
  [vstack 10
   [lbl "Checkbox states"]
   [cb-ui/checkbox {:checkbox/id "sb-cb-unchecked" :skin sk
                    :checkbox/label "Unchecked option"
                    :checkbox/checked? false}]
   [cb-ui/checkbox {:checkbox/id "sb-cb-checked" :skin sk
                    :checkbox/label "Checked option"
                    :checkbox/checked? true}]
   [cb-tri-row sk tri-atom]
   [cb-ui/checkbox {:checkbox/id "sb-cb-disabled" :skin sk
                    :checkbox/label "Disabled option"
                    :checkbox/checked? true :checkbox/disabled? true}]
   [cb-ui/checkbox {:checkbox/id "sb-cb-error" :skin sk
                    :checkbox/label "Accept terms"
                    :checkbox/description "Required to publish"
                    :checkbox/helper "Review security checklist first"
                    :checkbox/error "You must accept terms to continue"}]
   [cb-group-block sk grp-atom]])

(defn- radio-horiz-block
  [sk horiz-atom]
  [vstack 8
   [lbl "Radio group (horizontal)"]
   [rg-ui/radio-group
    {:radio-group/id "sb-rg-horiz" :skin sk
     :radio-group/legend "Deployment tier"
     :radio-group/orientation :horizontal
     :radio-group/options plan-options
     :radio-group/value @horiz-atom
     :on-change #(reset! horiz-atom %)}]
   [readout "Horizontal value" (pr-str @horiz-atom)]])

(defn- radio-vert-block
  [sk vert-atom]
  [vstack 8
   [lbl "Radio group (vertical)"]
   [rg-ui/radio-group
    {:radio-group/id "sb-rg-vert" :skin sk
     :radio-group/legend "Release channel"
     :radio-group/orientation :vertical
     :radio-group/options release-options
     :radio-group/value @vert-atom
     :radio-group/helper "Arrow keys wrap and skip disabled options"
     :on-change #(reset! vert-atom %)}]
   [readout "Vertical value" (pr-str @vert-atom)]])

(defn- checkboxes-and-radios-view
  [{:keys [skin]}]
  (r/with-let [tri (r/atom {:checked? false :indet? true})
               grp (r/atom [:email])
               horiz (r/atom :pro)
               vert (r/atom :stable)]
    (let [sk (or skin :tailwind-md3)]
      [vstack 18
       [checkboxes-panel sk tri grp]
       [layout-ui/divider {:skin sk}]
       [radio-horiz-block sk horiz]
       [radio-vert-block sk vert]])))

(defn- sw-row
  [sk id label desc val-atom]
  [sw-ui/switch {:switch/id id :skin sk :switch/label label
                 :switch/description desc :switch/checked? @val-atom
                 :on-change #(reset! val-atom %)}])

(defn- switch-settings-view
  [{:keys [skin]}]
  (r/with-let [notifs (r/atom true)
               compact (r/atom false)
               telemetry (r/atom true)]
    (let [sk (or skin :tailwind-md3)
          snap {:notifs @notifs :compact @compact :telemetry @telemetry}]
      [vstack 12
       [lbl "Settings panel"]
       [sw-row sk "sb-sw-notifs" "Build notifications"
        "Show banners when shadow-cljs finishes" notifs]
       [sw-row sk "sb-sw-compact" "Compact density"
        "Tighten table rows and inspector spacing" compact]
       [sw-row sk "sb-sw-telemetry" "Local telemetry"
        "Record timings inside browser session only" telemetry]
       [sw-ui/switch {:switch/id "sb-sw-locked" :skin sk
                      :switch/label "Strict CSP (locked)"
                      :switch/description "Enforced by workspace policy"
                      :switch/checked? true :switch/disabled? true}]
       [readout "Settings" (pr-str snap)]])))

(defn- pagination-jumps
  [sk page]
  [hrow
   [btn-ui/button {:skin sk :size :xs :variant :tonal
                   :on-click #(reset! page 1)} "Jump 1"]
   [btn-ui/button {:skin sk :size :xs :variant :tonal
                   :on-click #(reset! page 10)} "Jump 10"]
   [btn-ui/button {:skin sk :size :xs :variant :tonal
                   :on-click #(reset! page 20)} "Jump 20"]])

(defn- pagination-view
  [{:keys [skin]}]
  (r/with-let [page (r/atom 10)]
    (let [sk (or skin :tailwind-md3)]
      [vstack 12
       [lbl "Interactive ellipsis window (20 pages / 200 items)"]
       [pg-ui/pagination
        {:pagination/id "sb-pg-main" :skin sk :pagination/page @page
         :pagination/page-size 10 :pagination/total-items 200
         :pagination/sibling-count 1 :pagination/boundary-count 1
         :pagination/show-summary? true :on-change #(reset! page %)}]
       [pagination-jumps sk page]
       [readout "Current page" @page]])))

(defn- file-upload-controls
  [sk files last-err]
  [hrow
   [btn-ui/button {:skin sk :size :xs :variant :tonal
                   :on-click #(do (reset! files seed-files)
                                  (reset! last-err nil))}
    "Reset sample files"]
   [btn-ui/button {:skin sk :size :xs :variant :default
                   :on-click #(reset! files [])}
    "Clear list"]])

(defn- file-upload-view
  [{:keys [skin]}]
  (r/with-let [files (r/atom seed-files)
               last-err (r/atom nil)]
    (let [sk (or skin :tailwind-md3)
          names (str/join ", " (map :file/name @files))]
      [vstack 12
       [lbl "MIME & size validated uploader (PDF/PNG/JPG, <= 2 MB, max 4)"]
       [fu-ui/file-upload
        {:file-upload/id "sb-fu-main" :skin sk
         :file-upload/label "Choose files or drop here"
         :file-upload/hint "Accepted: .pdf, .png, .jpg, image/* (max 2 MB)"
         :file-upload/accept ".pdf,.png,.jpg,image/*"
         :file-upload/max-size (* 2 1024 1024)
         :file-upload/multiple? true :file-upload/max-files 4
         :file-upload/files @files :on-change #(reset! files %)
         :on-error #(reset! last-err %)}]
       [file-upload-controls sk files last-err]
       [readout "Files" (if (seq names) names "(none)")]
       (when @last-err [readout "Last error" (pr-str @last-err)])])))

(defn- spinner-gems-block
  [sk]
  [vstack 8
   [lbl "Spinner (sizes, tones, show-label?)"]
   [hrow
    [load-ui/spinner {:skin sk :size :sm :label "Small" :show-label? true}]
    [load-ui/spinner {:skin sk :size :md :label "Medium" :show-label? true}]
    [load-ui/spinner {:skin sk :size :lg :label "Large" :show-label? true}]
    [load-ui/spinner {:skin sk :size :md :label "SR-only label"}]]
   (into [hrow]
         (for [t spinner-tones]
           ^{:key (name t)}
           [load-ui/spinner {:skin sk :size :sm :tone t
                             :label (name t) :show-label? true}]))])

(defn- skeleton-gems-block
  [sk]
  [vstack 8
   [lbl "Skeleton (:line, :circle, :rect)"]
   [hrow
    [load-ui/skeleton {:skin sk :variant :circle
                       :width "40px" :height "40px"}]
    [:div {:style {:flex "1" :minWidth "180px"}}
     [load-ui/skeleton {:skin sk :variant :line :lines 3}]]]
   [load-ui/skeleton {:skin sk :variant :rect :width "100%" :height "64px"}]])

(defn- icon-copy-row
  [sk copy-count]
  [hrow
   [btn-ui/icon-button {:skin sk :variant :default :size :sm
                        :aria-label "Refresh"} "R"]
   [btn-ui/icon-button {:skin sk :variant :primary :size :md
                        :aria-label "Add item"} "+"]
   [btn-ui/icon-button {:skin sk :variant :danger :size :sm
                        :aria-label "Delete item"} "x"]
   [btn-ui/copy-button {:skin sk :variant :tonal :size :sm
                        :copy/text "(prn :hello-cljs-components)"
                        :label "Copy snippet" :copied-label "Copied!"
                        :error-label "Clipboard blocked"
                        :on-copy #(swap! copy-count inc)}]
   [readout "Copies" @copy-count]])

(defn- loading-and-empty-gems-view
  [{:keys [skin]}]
  (r/with-let [copy-count (r/atom 0)]
    (let [sk (or skin :tailwind-md3)]
      [vstack 16
       [lbl "icon-button & copy-button"]
       [icon-copy-row sk copy-count]
       [lbl "empty-state"]
       [empty-ui/empty-state
        {:skin sk :empty/role "status" :empty/icon "[ ]"
         :empty/title "No deployments yet"
         :empty/description "Push a release tag to create your first build."
         :empty/actions [btn-ui/button {:skin sk :variant :primary :size :sm}
                         "Create release"]}]
       [layout-ui/divider {:skin sk}]
       [spinner-gems-block sk]
       [skeleton-gems-block sk]])))

(defn- portal-demo-block
  [sk portal-on?]
  [vstack 8
   [lbl "portal (portal-target + portal-to)"]
   [hrow
    [btn-ui/button {:skin sk :size :xs :variant :primary
                    :on-click #(swap! portal-on? not)}
     (if @portal-on? "Unmount portal content" "Send to portal")]
    [portal-ui/portal-target
     {:portal/id :sb-p0-portal
      :style {:padding "8px 12px" :minWidth "200px"
              :border "1px dashed currentColor" :borderRadius "8px"}}
     [:span {:style {:fontSize "12px" :opacity "0.65"}} "Portal target: "]]]
   (when @portal-on?
     (portal-ui/portal-to
      :sb-p0-portal
      [:strong {:style {:fontSize "12px"}} "Mounted via portal-to!"]))])

(defn- theme-switcher-block
  [sk theme-atom]
  (let [set-theme! #(do (reset! theme-atom %) (bridge/apply-theme! %))]
    [vstack 8
     [lbl "theme-switcher (theme-toggle + standalone theme-select)"]
     [ts-ui/theme-toggle {:skin sk :value @theme-atom :on-change set-theme!
                          :theme/group-label "Quick theme"
                          :theme/show-select? true}]
     [hrow
      [ts-ui/theme-select {:skin sk :value @theme-atom :on-change set-theme!
                           :aria-label "Standalone theme select"}]
      [readout "Active theme" (name @theme-atom)]]]))

(defn- divider-skip-block
  [sk]
  [vstack 8
   [lbl "skip-link (focus to reveal) & divider (:horizontal/:vertical)"]
   [layout-ui/skip-link {:skin sk :href "#sb-p0-gems-main"
                         :label "Skip to main content"}]
   [:div {:id "sb-p0-gems-main" :style {:fontSize "12px"}}
    "Horizontal divider below:"]
   [layout-ui/divider {:skin sk :orientation :horizontal}]
   [:div {:style {:display "flex" :alignItems "center"
                  :gap "12px" :height "28px"}}
    [:span {:style {:fontSize "12px"}} "Left"]
    [layout-ui/divider {:skin sk :orientation :vertical}]
    [:span {:style {:fontSize "12px"}} "Right"]]])

(defn- disclosure-demo-block
  [sk open?]
  [vstack 8
   [lbl "disclosure (local & controlled)"]
   [disc-ui/disclosure {:skin sk :disclosure/id "sb-disc-local"
                        :disclosure/label "Show release notes (local)"
                        :disclosure/open-label "Hide release notes"}
    [:p {:style {:fontSize "12px" :margin "6px 0 0"}}
     "Uncontrolled disclosure toggled locally inside Reagent."]]
   [disc-ui/disclosure {:skin sk :disclosure/id "sb-disc-ctrl"
                        :disclosure/label "Advanced config (controlled)"
                        :disclosure/keep-mounted? true
                        :disclosure/open? @open?
                        :on-toggle #(reset! open? %)}
    [:p {:style {:fontSize "12px" :margin "6px 0 0"}}
     "Kept mounted with hidden attribute when collapsed."]]])

(defn- layout-and-utility-gems-view
  [{:keys [skin]}]
  (r/with-let [open? (r/atom false)
               theme-atom (r/atom :system)
               portal-on? (r/atom true)]
    (let [sk (or skin :tailwind-md3)]
      [vstack 12
       [divider-skip-block sk]
       [disclosure-demo-block sk open?]
       [layout-ui/divider {:skin sk}]
       [theme-switcher-block sk theme-atom]
       [portal-demo-block sk portal-on?]])))

(defn- form-parity-bottom
  [sk s]
  [:<>
   [pg-ui/pagination {:pagination/id (str "sb-par-pg-" s) :skin sk
                      :pagination/page 3 :pagination/total-pages 8}]
   [fu-ui/file-upload {:file-upload/id (str "sb-par-fu-" s) :skin sk
                       :file-upload/label "Upload"}]
   [hrow [load-ui/spinner {:skin sk :size :sm :label "Wait"}]
    [btn-ui/copy-button {:skin sk :copy/text "ok" :label "Copy"}]]
   [disc-ui/disclosure {:skin sk :disclosure/id (str "sb-par-d-" s)
                        :disclosure/label "Details"} "Hidden details."]])

(defn- form-parity-card
  [sk]
  (let [s (name sk)]
    [vstack 10
     [lbl (str ":" s)]
     [cb-ui/checkbox {:checkbox/id (str "sb-par-cb-" s) :skin sk
                      :checkbox/label "Enable audit log"
                      :checkbox/checked? true}]
     [rg-ui/radio-group {:radio-group/id (str "sb-par-rg-" s) :skin sk
                         :radio-group/legend "Mode"
                         :radio-group/orientation :horizontal
                         :radio-group/options [:fast :safe]
                         :radio-group/value :fast}]
     [sw-ui/switch {:switch/id (str "sb-par-sw-" s) :skin sk
                    :switch/label "Auto-save" :switch/checked? true}]
     [form-parity-bottom sk s]]))

(defn- forms-parity-view
  [_]
  [:div {:style {:display "grid" :gap "16px"
                 :gridTemplateColumns "repeat(auto-fit, minmax(240px, 1fr))"}}
   (for [sk all-skins]
     ^{:key (name sk)} [form-parity-card sk])])

(def CheckboxesAndRadiosStory
  (bridge/reagent->react checkboxes-and-radios-view))
(def SwitchSettingsStory (bridge/reagent->react switch-settings-view))
(def PaginationStory (bridge/reagent->react pagination-view))
(def FileUploadStory (bridge/reagent->react file-upload-view))
(def LoadingAndEmptyGemsStory
  (bridge/reagent->react loading-and-empty-gems-view))
(def LayoutAndUtilityGemsStory
  (bridge/reagent->react layout-and-utility-gems-view))
(def P0FormsSkinParityStory (bridge/reagent->react forms-parity-view))
