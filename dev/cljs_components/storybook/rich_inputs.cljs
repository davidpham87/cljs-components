(ns cljs-components.storybook.rich-inputs
  "Storybook showcases for widgets inputs, navigation, and display UI."
  (:require [cljs-components.storybook.bridge :as bridge]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.accordion :as acc-ui]
            [cljs-components.ui.avatar :as av-ui]
            [cljs-components.ui.breadcrumb :as bc-ui]
            [cljs-components.ui.inline-edit :as ie-ui]
            [cljs-components.ui.slider :as sl-ui]
            [cljs-components.ui.tag-input :as ti-ui]
            [cljs-components.ui.toggle-group :as tg-ui]
            [clojure.string :as str]
            [reagent.core :as r]))

(def ^:private all-skins [:tailwind-md3 :semantic-css :unstyled])
(def ^:private avatar-sizes [:xs :sm :md :lg])
(def ^:private avatar-statuses [:online :away :busy :offline])

(def ^:private acc-items
  [{:item/id :arch :item/title "Four-layer architecture"
    :item/content "Headless .cljc, Re-frame, skins, and thin Reagent UI."}
   {:item/id :skins :item/title "Open skin parity"
    :item/content "All 64 components ship tailwind-md3, semantic, unstyled."}
   {:item/id :locked :item/title "Disabled section"
    :item/disabled? true :item/content "Skipped by Arrow navigation."}
   {:item/id :a11y :item/title "WAI-ARIA keyboard support"
    :item/content "Use ArrowUp, ArrowDown, Home, End between triggers."}])

(def ^:private bc-items
  [{:item/label "Workspace" :item/href "#ws"}
   {:item/label "Packages" :item/href "#pkg"}
   {:item/label "cljs-components" :item/href "#cc"}
   {:item/label "src" :item/href "#src"}
   {:item/label "ui" :item/href "#ui"}
   {:item/label "breadcrumb.cljs"}])

(def ^:private slider-marks
  [{:mark/value 0 :mark/label "0%"}
   {:mark/value 25 :mark/label "25%"}
   {:mark/value 50 :mark/label "50%"}
   {:mark/value 75 :mark/label "75%"}
   {:mark/value 100 :mark/label "100%"}])

(def ^:private tag-suggestions
  ["clojure" "clojurescript" "babashka" "reagent" "re-frame" "malli" "aria"])

(def ^:private align-options
  [{:option/value :left :option/label "Left"}
   {:option/value :center :option/label "Center"}
   {:option/value :right :option/label "Right"}
   {:option/value :justify :option/label "Justify" :option/disabled? true}])

(def ^:private format-options
  [{:option/value :bold :option/label "Bold"}
   {:option/value :italic :option/label "Italic"}
   {:option/value :code :option/label "Code"}])

(defn- vstack
  [gap & children]
  (into [:div {:style {:display "flex" :flexDirection "column"
                       :gap (str gap "px")}}]
        children))

(defn- hrow
  [& children]
  (into [:div {:style {:display "flex" :flexWrap "wrap"
                       :gap "12px" :alignItems "center"}}]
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

(defn- accordion-view
  [{:keys [skin]}]
  (r/with-let [single-exp (r/atom #{:arch})
               multi-exp (r/atom #{:arch :skins})]
    (let [sk (or skin :tailwind-md3)]
      [vstack 16
       [lbl "Single collapsible (ArrowUp/Down/Home/End skips disabled)"]
       [acc-ui/accordion
        {:accordion/id "sb-wg-acc-single" :skin sk
         :accordion/items acc-items :accordion/collapsible? true
         :accordion/expanded @single-exp
         :on-change #(reset! single-exp %)}]
       [readout "Single expanded" (pr-str @single-exp)]
       [lbl "Multi-open accordion (:accordion/multiple? true)"]
       [acc-ui/accordion
        {:accordion/id "sb-wg-acc-multi" :skin sk
         :accordion/items acc-items :accordion/multiple? true
         :accordion/expanded @multi-exp
         :on-change #(reset! multi-exp %)}]
       [readout "Multi expanded" (pr-str @multi-exp)]])))

(defn- breadcrumb-block
  [sk]
  [vstack 10
   [lbl "Breadcrumb (full path)"]
   [bc-ui/breadcrumb {:skin sk :breadcrumb/items bc-items
                      :breadcrumb/aria-label "Full path"}]
   [lbl "Breadcrumb (:breadcrumb/max-items 4 with ellipsis)"]
   [bc-ui/breadcrumb {:skin sk :breadcrumb/items bc-items
                      :breadcrumb/max-items 4 :breadcrumb/separator "›"
                      :breadcrumb/aria-label "Truncated path"}]])

(defn- avatar-row-sizes
  [sk]
  [hrow
   (for [sz avatar-sizes]
     ^{:key (name sz)}
     [av-ui/avatar {:skin sk :avatar/name "Rich Hickey"
                    :avatar/size sz :avatar/shape :circle}])
   [av-ui/avatar {:skin sk :avatar/name "Ada Lovelace"
                  :avatar/size :md :avatar/shape :square}]
   [av-ui/avatar {:skin sk :avatar/src "data:image/gif;base64,invalid"
                  :avatar/name "Fallback User" :avatar/size :md}]])

(defn- avatar-row-statuses
  [sk]
  [hrow
   (for [st avatar-statuses]
     ^{:key (name st)}
     [av-ui/avatar {:skin sk :avatar/name (str (name st) " User")
                    :avatar/size :md :avatar/status st}])])

(defn- breadcrumb-and-avatar-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [vstack 18
     [breadcrumb-block sk]
     [lbl "Avatar sizes (:xs-:lg), shapes, and image error fallback"]
     [avatar-row-sizes sk]
     [lbl "Avatar statuses (:online, :away, :busy, :offline)"]
     [avatar-row-statuses sk]]))

(defn- slider-range-block
  [sk rng]
  [vstack 6
   [lbl "Dual-thumb range slider ([lo hi])"]
   [sl-ui/slider
    {:slider/id "sb-wg-sl-range" :skin sk :slider/mode :range
     :slider/label "Latency budget" :slider/min 0 :slider/max 100
     :slider/step 5 :slider/format-value #(str % " ms")
     :slider/value @rng :on-change #(reset! rng %)}]
   [readout "Range value" (pr-str @rng)]])

(defn- slider-view
  [{:keys [skin]}]
  (r/with-let [vol (r/atom 50)
               rng (r/atom [20 75])]
    (let [sk (or skin :tailwind-md3)]
      [vstack 20
       [lbl "Single-thumb slider with marks"]
       [sl-ui/slider
        {:slider/id "sb-wg-sl-single" :skin sk :slider/label "Volume"
         :slider/min 0 :slider/max 100 :slider/step 5
         :slider/marks slider-marks :slider/format-value #(str % "%")
         :slider/value @vol :on-change #(reset! vol %)}]
       [readout "Single value" @vol]
       [slider-range-block sk rng]])))

(defn- tag-input-view
  [{:keys [skin]}]
  (r/with-let [tags (r/atom ["clojure" "aria"])]
    (let [sk (or skin :tailwind-md3)]
      [vstack 12
       [lbl "Tag input (dedupe, max 5, suggestions, Enter/comma/Backspace)"]
       [ti-ui/tag-input
        {:tag-input/id "sb-wg-tags" :skin sk
         :tag-input/label "Topics"
         :tag-input/placeholder "Add topic..."
         :tag-input/max-tags 5
         :tag-input/suggestions tag-suggestions
         :tag-input/tags @tags
         :on-change #(reset! tags %)}]
       [readout "Tag count" (str (count @tags) "/5")]
       [readout "Tags" (if (seq @tags) (str/join ", " @tags) "(none)")]])))

(defn- toggle-group-rtl
  [sk rtl-align]
  [vstack 6
   [lbl "RTL arrow reversal preview (:toggle-group/dir :rtl)"]
   [:div {:dir "rtl"}
    [tg-ui/toggle-group
     {:toggle-group/id "sb-wg-tg-rtl" :skin sk :toggle-group/dir :rtl
      :toggle-group/type :single :toggle-group/options align-options
      :toggle-group/value @rtl-align
      :on-change #(reset! rtl-align %)}]]])

(defn- toggle-group-view
  [{:keys [skin]}]
  (r/with-let [align (r/atom :left)
               rtl-align (r/atom :center)
               fmts (r/atom [:bold])]
    (let [sk (or skin :tailwind-md3)]
      [vstack 16
       [lbl "Single mode (radiogroup)"]
       [tg-ui/toggle-group
        {:toggle-group/id "sb-wg-tg-single" :skin sk
         :toggle-group/type :single :toggle-group/options align-options
         :toggle-group/value @align :on-change #(reset! align %)}]
       [readout "Single value" (pr-str @align)]
       [lbl "Multiple pressed mode"]
       [tg-ui/toggle-group
        {:toggle-group/id "sb-wg-tg-multi" :skin sk
         :toggle-group/type :multiple :toggle-group/options format-options
         :toggle-group/value @fmts :on-change #(reset! fmts %)}]
       [readout "Multiple values" (pr-str @fmts)]
       [toggle-group-rtl sk rtl-align]])))

(defn- inline-edit-note
  [sk note]
  [vstack 6
   [lbl "Inline edit (custom button labels)"]
   [ie-ui/inline-edit
    {:inline-edit/id "sb-wg-ie-note" :skin sk
     :inline-edit/value @note :inline-edit/save-label "Apply"
     :inline-edit/cancel-label "Revert" :on-commit #(reset! note %)}]
   [readout "Committed note" (pr-str @note)]])

(defn- inline-edit-view
  [{:keys [skin]}]
  (r/with-let [title (r/atom "cljs-components v1.0")
               note (r/atom "Click to edit; Enter saves, Esc cancels.")]
    (let [sk (or skin :tailwind-md3)]
      [vstack 16
       [lbl "Inline edit (required, Enter commits, Escape cancels)"]
       [ie-ui/inline-edit
        {:inline-edit/id "sb-wg-ie-title" :skin sk :inline-edit/value @title
         :inline-edit/placeholder "Project title" :input/required? true
         :on-commit #(reset! title %)}]
       [readout "Committed title" (pr-str @title)]
       [inline-edit-note sk note]])))

(defn- rich-inputs-parity-bottom
  [sk s]
  [:<>
   [sl-ui/slider {:slider/id (str "sb-ri-par-sl-" s) :skin sk
                  :slider/label "Gain" :slider/default-value 40}]
   [ti-ui/tag-input {:tag-input/id (str "sb-ri-par-ti-" s) :skin sk
                     :tag-input/label "Tags"
                     :tag-input/default-tags ["cljs" "ui"]}]
   [tg-ui/toggle-group {:toggle-group/id (str "sb-ri-par-tg-" s) :skin sk
                        :toggle-group/options [:day :week :month]
                        :toggle-group/default-value :week}]
   [ie-ui/inline-edit {:inline-edit/id (str "sb-ri-par-ie-" s) :skin sk
                       :inline-edit/value "Editable label"}]])

(defn- rich-inputs-parity-card
  [sk]
  (let [s (name sk)]
    [vstack 12
     [lbl (str ":" s)]
     [acc-ui/accordion {:accordion/id (str "sb-ri-par-acc-" s) :skin sk
                        :accordion/items (take 2 acc-items)
                        :accordion/default-expanded #{:arch}}]
     [bc-ui/breadcrumb {:skin sk :breadcrumb/items (take 3 bc-items)}]
     [hrow
      [av-ui/avatar {:skin sk :avatar/name "Grace Hopper"
                     :avatar/size :sm :avatar/status :online}]
      [av-ui/avatar {:skin sk :avatar/name "Alan Kay"
                     :avatar/size :md :avatar/shape :square}]]
     [rich-inputs-parity-bottom sk s]]))

(defn- rich-inputs-parity-view
  [_]
  [:div {:style {:display "grid" :gap "16px"
                 :gridTemplateColumns "repeat(auto-fit, minmax(240px, 1fr))"}}
   (for [sk all-skins]
     ^{:key (name sk)} [rich-inputs-parity-card sk])])

(def AccordionStory (bridge/reagent->react accordion-view))
(def BreadcrumbAndAvatarStory
  (bridge/reagent->react breadcrumb-and-avatar-view))
(def SliderStory (bridge/reagent->react slider-view))
(def TagInputStory (bridge/reagent->react tag-input-view))
(def ToggleGroupStory (bridge/reagent->react toggle-group-view))
(def InlineEditStory (bridge/reagent->react inline-edit-view))
(def RichInputsSkinParityStory (bridge/reagent->react rich-inputs-parity-view))
