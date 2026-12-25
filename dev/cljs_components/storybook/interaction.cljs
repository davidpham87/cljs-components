(ns cljs-components.storybook.interaction
  "Storybook showcases for data UX, forms, and resizable split-view."
  (:require [cljs-components.storybook.bridge :as bridge]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.button :as btn-ui]
            [cljs-components.ui.context-menu :as cm-ui]
            [cljs-components.ui.form-controller :as fc-ui]
            [cljs-components.ui.scroll-area :as sa-ui]
            [cljs-components.ui.split-view :as sv-ui]
            [cljs-components.ui.toolbar :as tb-ui]
            [clojure.string :as str]
            [reagent.core :as r]))

(def ^:private all-skins [:tailwind-md3 :semantic-css :unstyled])

(def ^:private ctx-items
  [{:item/id :copy :item/label "Copy path" :item/shortcut "Ctrl+C"}
   {:item/id :rename :item/label "Rename" :item/shortcut "F2"}
   {:item/id :sep-1 :item/kind :separator}
   {:item/id :lock :item/label "Freeze (disabled)" :item/disabled? true}
   {:item/id :delete :item/label "Delete" :item/shortcut "Del"}])

(def ^:private toolbar-items
  [{:item/id :bold :item/label "Bold" :item/pressed? true}
   {:item/id :italic :item/label "Italic" :item/pressed? false}
   {:item/id :sep-1 :item/kind :separator}
   {:item/id :align-l :item/label "Left"}
   {:item/id :align-r :item/label "Right" :item/disabled? true}
   {:item/id :reset :item/label "Reset"}])

(def ^:private project-schema
  [:map
   [:name [:string {:min 3 :max 32}]]
   [:email [:re #"^[^@\s]+@[^@\s]+\.[^@\s]+$"]]])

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

(defn- append-log!
  [log id item]
  (let [entry (str (name id) " (" (:item/label item) ")")]
    (swap! log #(vec (take-last 5 (conj % entry))))))

(defn- context-menu-view
  [{:keys [skin]}]
  (r/with-let [log (r/atom [])]
    (let [sk (or skin :tailwind-md3)]
      [vstack 12
       [lbl "Right-click or press Shift+F10 on the surface below"]
       [cm-ui/context-menu
        {:menu/id "sb-du-cm" :skin sk :menu/items ctx-items
         :on-select #(append-log! log %1 %2)}
        [:div {:style {:padding "28px 20px" :borderRadius "10px"
                       :border "1px dashed currentColor"
                       :textAlign "center" :fontSize "13px"}}
         "Right-click anywhere here (or focus and press Shift+F10)"]]
       [readout "Action log"
        (if (seq @log) (str/join " | " @log) "(none yet)")]])))

(defn- toolbar-view
  [{:keys [skin]}]
  (r/with-let [rtl? (r/atom false)
               last-act (r/atom "(none)")]
    (let [sk (or skin :tailwind-md3)
          dir (if @rtl? :rtl :ltr)]
      [vstack 12
       [lbl "Roving-focus toolbar (ArrowLeft/Right, Home/End, RTL toggle)"]
       [hrow
        [btn-ui/button {:skin sk :size :xs :variant :tonal
                        :on-click #(swap! rtl? not)}
         (if @rtl? "Switch to LTR" "Switch to RTL")]
        [readout "Direction" (name dir)]
        [readout "Last action" @last-act]]
       ^{:key (name dir)}
       [tb-ui/toolbar
        {:toolbar/id (str "sb-du-tb-" (name dir)) :skin sk
         :toolbar/dir dir :toolbar/aria-label "Editor formatting"
         :toolbar/items toolbar-items
         :on-action (fn [id _] (reset! last-act (name id)))}]])))

(defn- scroll-area-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    [vstack 10
     [lbl "Scroll container with 4 directional overflow shadows"]
     [sa-ui/scroll-area
      {:skin sk :scroll/orientation :both
       :scroll/max-height "200px" :scroll/max-width "420px"
       :scroll/aria-label "Component matrix"}
      [:div {:style {:display "grid" :gap "8px" :width "640px"
                     :gridTemplateColumns "repeat(6, 1fr)" :padding "12px"}}
       (for [i (range 1 37)]
         ^{:key i}
         [:div {:style {:padding "12px" :borderRadius "8px"
                        :border "1px solid currentColor"
                        :textAlign "center" :fontSize "12px"}}
          (str "Cell " i)])]]]))

(defn- form-input-row
  [id label type val err on-change on-blur]
  [:label {:style {:display "flex" :flexDirection "column" :gap "4px"
                   :fontSize "12px"}}
   label
   [:input {:id id :type type :value (or val "")
            :on-change on-change :on-blur on-blur
            :style {:padding "6px 8px" :borderRadius "6px"
                    :border "1px solid currentColor"}}]
   (when err
     [:span {:style {:fontSize "11px" :color "var(--cc-danger, #dc2626)"}}
      err])])

(defn- render-form-fields
  [sk {:keys [values errors dirty? set-field! touch-field! reset!]}]
  [vstack 10
   [readout "Dirty" (str dirty?)]
   [form-input-row "sb-du-fc-name" "Project name (3-32 chars)" "text"
    (:name values) (:name errors)
    #(set-field! :name (.. % -target -value)) #(touch-field! :name)]
   [form-input-row "sb-du-fc-email" "Owner email" "email"
    (:email values) (:email errors)
    #(set-field! :email (.. % -target -value)) #(touch-field! :email)]
   [hrow
    [btn-ui/button {:skin sk :variant :primary :size :sm :type "submit"}
     "Submit"]
    [btn-ui/button {:skin sk :variant :default :size :sm :type "button"
                    :on-click #(reset!)} "Reset"]]])

(defn- form-controller-view
  [{:keys [skin]}]
  (r/with-let [saved (r/atom "(not submitted)")]
    (let [sk (or skin :tailwind-md3)]
      [vstack 12
       [lbl "Malli schema form (submit invalid to show alert summary)"]
       [fc-ui/form-controller
        {:form/id "sb-du-fc" :skin sk :form/schema project-schema
         :form/initial {:name "cl" :email "bad-email"}
         :on-submit #(reset! saved (pr-str %))}
        #(render-form-fields sk %)]
       [readout "Last valid submit" @saved]])))

(defn- resizable-split-view
  [{:keys [skin]}]
  (r/with-let [pct (r/atom 40)]
    (let [sk (or skin :tailwind-md3)]
      [vstack 12
       [lbl "Resizable split-view (drag handle, Arrows, Enter to reset)"]
       [readout "Left pane width" (str @pct "%")]
       [sv-ui/split-view
        {:split/id "sb-du-sv" :skin sk :split/resizable? true
         :split/ratio :1-1 :split/pct @pct
         :split/min-pct 25 :split/max-pct 75
         :split/left-label "Editor" :split/right-label "Preview"
         :on-pct-change #(reset! pct %)}
        [:div {:style {:padding "16px" :fontSize "12px"}}
         "Left pane (drag handle or press ArrowLeft/ArrowRight)."]
        [:div {:style {:padding "16px" :fontSize "12px"}}
         "Right pane (Shift+Arrow steps 10%, Enter resets ratio)."]]])))

(defn- interaction-parity-card
  [sk]
  (let [s (name sk)]
    [vstack 10
     [lbl (str ":" s)]
     [tb-ui/toolbar {:toolbar/id (str "sb-du-par-tb-" s) :skin sk
                     :toolbar/items (take 4 toolbar-items)}]
     [sv-ui/split-view {:split/id (str "sb-du-par-sv-" s) :skin sk
                        :split/resizable? true :split/pct 50
                        :split/left-label "A" :split/right-label "B"}
      [:div {:style {:padding "8px" :fontSize "11px"}} "Left"]
      [:div {:style {:padding "8px" :fontSize "11px"}} "Right"]]]))

(defn- interaction-parity-view
  [_]
  [:div {:style {:display "grid" :gap "16px"
                 :gridTemplateColumns "repeat(auto-fit, minmax(260px, 1fr))"}}
   (for [sk all-skins]
     ^{:key (name sk)} [interaction-parity-card sk])])

(def ContextMenuStory (bridge/reagent->react context-menu-view))
(def ToolbarStory (bridge/reagent->react toolbar-view))
(def ScrollAreaStory (bridge/reagent->react scroll-area-view))
(def FormControllerStory (bridge/reagent->react form-controller-view))
(def ResizableSplitViewStory (bridge/reagent->react resizable-split-view))
(def InteractionSkinParityStory (bridge/reagent->react interaction-parity-view))
