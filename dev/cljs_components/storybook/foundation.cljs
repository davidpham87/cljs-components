(ns cljs-components.storybook.foundation
  "Foundation Storybook showcases for theme tokens and open skin parity."
  (:require [cljs-components.storybook.bridge :as bridge]
            [cljs-components.style.core :as style]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.theme :as theme]
            [cljs-components.theme.palettes :as palettes]
            [cljs-components.ui.text-input :as ui]
            [reagent.core :as r]))

(def ^:private token-categories
  [{:title "Surfaces"
    :tokens [{:label "Page Background" :css-var "--cc-bg-page"}
             {:label "Surface" :css-var "--cc-surface"}
             {:label "Surface High" :css-var "--cc-surface-high"}
             {:label "Input Background" :css-var "--cc-input-bg"}]}
   {:title "Text"
    :tokens [{:label "Primary Text" :css-var "--cc-text-primary"}
             {:label "Secondary Text" :css-var "--cc-text-secondary"}
             {:label "Accent Text" :css-var "--cc-text-accent"}]}
   {:title "Accents & Interaction"
    :tokens [{:label "Primary" :css-var "--cc-primary"}
             {:label "On Primary" :css-var "--cc-on-primary"}
             {:label "Focus Ring" :css-var "--cc-focus-ring"}
             {:label "State Hover" :css-var "--cc-state-hover"}]}
   {:title "Borders"
    :tokens [{:label "Border" :css-var "--cc-border"}
             {:label "Border Subtle" :css-var "--cc-border-subtle"}]}
   {:title "Status"
    :tokens [{:label "Danger" :css-var "--cc-danger"}
             {:label "Error Bg" :css-var "--cc-error-bg"}
             {:label "Info" :css-var "--cc-info"}
             {:label "Info Bg" :css-var "--cc-info-bg"}
             {:label "Success" :css-var "--cc-success"}
             {:label "Success Bg" :css-var "--cc-success-bg"}
             {:label "Warning" :css-var "--cc-warning"}
             {:label "Warning Bg" :css-var "--cc-warning-bg"}]}
   {:title "Syntax"
    :tokens [{:label "Keyword" :css-var "--syntax-keyword"}
             {:label "Key" :css-var "--syntax-key"}
             {:label "String" :css-var "--syntax-string"}
             {:label "Number" :css-var "--syntax-number"}
             {:label "Boolean" :css-var "--syntax-boolean"}
             {:label "Comment" :css-var "--syntax-comment"}
             {:label "Tag" :css-var "--syntax-tag"}
             {:label "Bracket" :css-var "--syntax-bracket"}]}])

(def ^:private token-swatches
  (vec (take 8 (mapcat :tokens token-categories))))

(def ^:private all-skins
  [{:skin :tailwind-md3 :label "Tailwind MD3 (:tailwind-md3)"}
   {:skin :semantic-css :label "Semantic CSS (:semantic-css)"}
   {:skin :unstyled :label "Unstyled (:unstyled)"}])

(def ^:private palette-chip-keys
  [:portal.colors/background :portal.colors/background2
   :portal.colors/text :portal.colors/boolean
   :portal.colors/keyword :portal.colors/tag
   :portal.colors/number :portal.colors/uri
   :portal.colors/border :portal.colors/exception])

;; Demo custom skin registered via open multimethod dispatch.
(defmethod style/resolve-skin [:sb-custom-demo :surface]
  [_ _ _]
  {:root (str "rounded-3xl border-2 border-dashed border-amber-500 "
              "bg-amber-50/70 dark:bg-amber-950/30 p-5 shadow-sm "
              "text-[var(--cc-text-primary)]")
   :header "mb-3 flex items-center justify-between gap-2"
   :title (str "font-mono text-xs font-bold uppercase tracking-widest "
               "text-amber-700 dark:text-amber-300")
   :body "flex flex-col gap-3 text-sm"})

(defmethod style/resolve-skin [:sb-custom-demo :swatch]
  [_ _ _]
  {:root (str "flex items-center gap-3 rounded-full border "
              "border-amber-400/70 bg-[var(--cc-surface)] px-3 py-1.5")
   :chip "h-6 w-6 shrink-0 rounded-full border border-amber-500/60"
   :label "truncate text-xs font-semibold text-amber-900 dark:text-amber-100"
   :value "truncate font-mono text-[11px] text-[var(--cc-text-secondary)]"})

(defmethod style/resolve-skin [:sb-custom-demo :text-field]
  [_ _ state]
  (let [inv? (false? (:input/valid? state))]
    {:root "flex flex-col gap-1.5 w-full"
     :label "font-mono text-xs font-bold uppercase text-amber-700"
     :helper "text-xs text-[var(--cc-text-secondary)]"
     :control (if inv?
                (str "flex items-center gap-2 rounded-full border-2 "
                     "border-red-500 bg-[var(--cc-input-bg)] px-4 py-2")
                (str "flex items-center gap-2 rounded-full border-2 "
                     "border-amber-500 bg-[var(--cc-input-bg)] px-4 py-2"))
     :input "min-w-0 flex-1 bg-transparent text-sm outline-none"
     :clear-btn "rounded-full px-2 py-0.5 text-xs bg-amber-500/20"
     :error "text-xs font-semibold text-[var(--cc-danger)]"}))

(defn- swatch-item
  [skin {:keys [label css-var]}]
  (let [slots (style/resolve-slots {:skin skin} :swatch {})
        chip-style {:backgroundColor (str "var(" css-var ")")}]
    [:div (style/slot-attrs slots :root {:data-state "idle"})
     [:span (style/slot-attrs slots :chip nil {:style chip-style})]
     [:div {:style {:minWidth 0}}
      [:div (style/slot-attrs slots :label) label]
      [:div (style/slot-attrs slots :value) css-var]]]))

(defn- surface-card
  [{:keys [skin title body-items slots slot-mode class]}]
  (let [cfg (cond-> {:skin skin}
              slots (assoc :slots slots)
              slot-mode (assoc :slot-mode slot-mode)
              class (assoc :class class))
        resolved (style/resolve-slots cfg :surface {})]
    [:section (style/slot-attrs resolved :root {:data-state "idle"})
     [:div (style/slot-attrs resolved :header)
      [:h3 (style/slot-attrs resolved :title) title]]
     (into [:div (style/slot-attrs resolved :body)] body-items)]))

(defn- theme-showcase-view
  [{:keys [skin title]}]
  (let [active-skin (or skin :tailwind-md3)
        items (mapv #(swatch-item active-skin %) token-swatches)]
    [surface-card {:skin active-skin
                   :title (or title "Foundation Design Tokens")
                   :body-items items}]))

(defn- skin-showcase-view
  [{:keys [title]}]
  (let [heading (or title "Open Skin Parity")]
    [:div {:style {:display "grid"
                   :gridTemplateColumns "repeat(auto-fit, minmax(240px, 1fr))"
                   :gap "16px"}}
     (for [{:keys [skin label]} all-skins]
       ^{:key (name skin)}
       [surface-card
        {:skin skin
         :title (str heading " - " label)
         :body-items [(swatch-item skin (first token-swatches))
                      (swatch-item skin (nth token-swatches 3))
                      (swatch-item skin (nth token-swatches 6))]}])]))

(def ^:private grid-220
  {:display "grid" :gap "12px"
   :gridTemplateColumns "repeat(auto-fit, minmax(220px, 1fr))"})

(def ^:private grid-260
  {:display "grid" :gap "16px"
   :gridTemplateColumns "repeat(auto-fit, minmax(260px, 1fr))"})

(defn- palette-card-style
  [pal selected?]
  {:border (str (if selected? "2px solid " "1px solid ")
                (if selected?
                  (:portal.colors/boolean pal)
                  (:portal.colors/border pal)))
   :borderRadius "12px" :padding "12px" :gap "10px"
   :display "flex" :flexDirection "column"
   :backgroundColor (:portal.colors/background pal)
   :color (:portal.colors/text pal)})

(defn- palette-apply-btn
  [active-id key pal]
  {:type "button"
   :on-click (fn []
               (reset! active-id key)
               (theme/apply-theme-fx! {:theme/id key :theme/persist? false}))
   :style {:alignSelf "flex-start" :fontSize "11px" :cursor "pointer"
           :padding "4px 10px" :borderRadius "9999px"
           :border (str "1px solid " (:portal.colors/border pal))
           :backgroundColor (:portal.colors/background2 pal)
           :color (:portal.colors/text pal)}})

(defn- palette-swatches-row
  [pal]
  (let [bdr (:portal.colors/border pal)]
    [:div {:style {:display "grid" :gap "4px"
                   :gridTemplateColumns "repeat(5, minmax(0, 1fr))"}}
     (for [ck palette-chip-keys]
       ^{:key (name ck)}
       [:span {:title (str (name ck) " " (get pal ck))
               :style {:height "20px" :borderRadius "4px"
                       :border (str "1px solid " bdr)
                       :backgroundColor (get pal ck)}}])]))

(defn- palette-card
  [active-id {:theme/keys [key label scheme]}]
  (let [pal (get palettes/theme-presets key)
        selected? (= @active-id key)]
    [:article {:style (palette-card-style pal selected?)}
     [:div {:style {:display "flex" :justifyContent "space-between"
                    :alignItems "center" :gap "8px"}}
      [:strong {:style {:fontSize "13px"}} label]
      [:span {:style {:fontSize "11px" :opacity 0.75}} (name scheme)]]
     [palette-swatches-row pal]
     [:button (palette-apply-btn active-id key pal)
      (if selected? "Active preview" "Preview theme")]]))

(defn- palette-grid-view
  [_props]
  (r/with-let [active-id (r/atom :light)]
    (let [presets (remove #(= :system (:theme/key %)) palettes/theme-catalog)]
      [:div {:style {:display "flex" :flexDirection "column" :gap "12px"}}
       [:p {:style {:margin 0 :fontSize "13px"
                    :color "var(--cc-text-secondary)"}}
        (str "All " (count presets) " built-in Portal-compatible palettes "
             "from theme/palettes.cljc. Click Preview to run "
             "theme/apply-theme-fx! (non-persisted).")]
       [:div {:style grid-220}
        (for [entry presets]
          ^{:key (name (:theme/key entry))}
          [palette-card active-id entry])]])))

(defn- token-categories-view
  [{:keys [skin]}]
  (let [active-skin (or skin :tailwind-md3)]
    [:div {:style {:display "flex" :flexDirection "column" :gap "16px"}}
     [:p {:style {:margin 0 :fontSize "13px"
                  :color "var(--cc-text-secondary)"}}
      (str "Tokens from tokens.css grouped by role. Motion token: "
           "--cc-ease-standard (cubic-bezier(0.2, 0, 0, 1)). "
           "No typography or radii CSS vars are defined in tokens.css.")]
     [:div {:style grid-260}
      (for [{:keys [title tokens]} token-categories]
        ^{:key title}
        [surface-card
         {:skin active-skin
          :title title
          :body-items (mapv #(swatch-item active-skin %) tokens)}])]]))

(defn- custom-skin-panel
  [skin title id label helper val]
  [surface-card
   {:skin skin :title title
    :body-items
    [(swatch-item skin (first token-swatches))
     (swatch-item skin (nth token-swatches 7))
     [ui/text-field {:input/id id :input/label label :input/helper helper
                     :input/value val :input/clearable? true :skin skin}]]}])

(defn- custom-skin-view
  [_props]
  [:div {:style grid-260}
   [custom-skin-panel :sb-custom-demo "Custom :sb-custom-demo (defmethod)"
    "sb-custom-skin-field" "Custom skinned field"
    "Styled via style/resolve-skin." "Amber dashed pill"]
   [custom-skin-panel :tailwind-md3 "Built-in :tailwind-md3 baseline"
    "sb-baseline-skin-field" "Default MD3 field"
    "Same component & props." "MD3 rounded box"]])

(def ^:private slot-override-demos
  [{:id "sb-slot-merge" :mode :merge
    :title ":slot-mode :merge (appends classes)"
    :note "Base padding/bg/border stay; ring-2 & italic underline are joined."
    :label "Merged field override"
    :helper "Base :control rounded/border kept." :value "Merged"
    :surface-slots {:root "ring-2 ring-emerald-500/60"
                    :title "italic underline"}
    :field-slots {:label "text-emerald-700 dark:text-emerald-300"
                  :control "ring-2 ring-emerald-500/40"}}
   {:id "sb-slot-replace" :mode :replace
    :title ":slot-mode :replace (per-slot swap)"
    :note "Only keys present in :slots are replaced; :body keeps base classes."
    :label "Replaced :control slot"
    :helper "Underline replaces box utility string." :value "Replaced"
    :surface-slots {:root "rounded-none border-4 border-rose-500 p-4"
                    :title "font-mono text-rose-600 font-bold"}
    :field-slots {:control (str "border-b-2 border-rose-500 "
                                "bg-transparent px-1 py-1")}}])

(defn- slot-override-card
  [base-skin {:keys [id mode title note label helper value
                     surface-slots field-slots]}]
  [surface-card
   {:skin base-skin :slot-mode mode :slots surface-slots :title title
    :body-items
    [[:p {:style {:margin 0 :fontSize "12px"}} note]
     [ui/text-field {:input/id id :input/label label :input/helper helper
                     :input/value value :skin base-skin
                     :slot-mode mode :slots field-slots}]]}])

(defn- slot-override-view
  [{:keys [skin]}]
  (let [base-skin (or skin :tailwind-md3)]
    [:div {:style grid-260}
     (for [demo slot-override-demos]
       ^{:key (:id demo)} [slot-override-card base-skin demo])]))

(def ThemeShowcase
  "React component export displaying CSS custom property swatches."
  (bridge/reagent->react theme-showcase-view))

(def SkinShowcase
  "React component export comparing :tailwind-md3, :semantic-css, :unstyled."
  (bridge/reagent->react skin-showcase-view))

(def PaletteGridStory
  "React export comparing all 12 built-in Portal-compatible palettes."
  (bridge/reagent->react palette-grid-view))

(def TokenCategoriesStory
  "React export displaying all CSS custom properties grouped by category."
  (bridge/reagent->react token-categories-view))

(def CustomSkinStory
  "React export showing custom :sb-custom-demo skin registration."
  (bridge/reagent->react custom-skin-view))

(def SlotOverrideStory
  "React export comparing :slot-mode :merge vs :replace overrides."
  (bridge/reagent->react slot-override-view))
