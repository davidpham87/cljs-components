(ns cljs-components.storybook.wave0
  "Wave 0 Storybook showcases for theme tokens and open skin parity."
  (:require [cljs-components.storybook.bridge :as bridge]
            [cljs-components.style.core :as style]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]))

(def ^:private token-swatches
  [{:label "Page Background" :css-var "--cc-bg-page"}
   {:label "Surface" :css-var "--cc-surface"}
   {:label "Surface High" :css-var "--cc-surface-high"}
   {:label "Primary" :css-var "--cc-primary"}
   {:label "Accent Text" :css-var "--cc-text-accent"}
   {:label "Border" :css-var "--cc-border"}
   {:label "Danger" :css-var "--cc-danger"}
   {:label "Focus Ring" :css-var "--cc-focus-ring"}])

(def ^:private all-skins
  [{:skin :tailwind-md3 :label "Tailwind MD3 (:tailwind-md3)"}
   {:skin :semantic-css :label "Semantic CSS (:semantic-css)"}
   {:skin :unstyled :label "Unstyled (:unstyled)"}])

(defn- swatch-item
  [skin {:keys [label css-var]}]
  (let [slots (style/resolve-slots {:skin skin} :swatch {})
        chip-style {:backgroundColor (str "var(" css-var ")")}]
    [:div (style/slot-attrs slots :root {:data-state "idle"})
     [:span (style/slot-attrs slots :chip nil {:style chip-style})]
     [:div
      [:div (style/slot-attrs slots :label) label]
      [:div (style/slot-attrs slots :value) css-var]]]))

(defn- surface-card
  [{:keys [skin title body-items]}]
  (let [slots (style/resolve-slots {:skin skin} :surface {})]
    [:section (style/slot-attrs slots :root {:data-state "idle"})
     [:div (style/slot-attrs slots :header)
      [:h3 (style/slot-attrs slots :title) title]]
     (into [:div (style/slot-attrs slots :body)] body-items)]))

(defn- theme-showcase-view
  [{:keys [skin title]}]
  (let [active-skin (or skin :tailwind-md3)
        items (mapv #(swatch-item active-skin %) token-swatches)]
    [surface-card {:skin active-skin
                   :title (or title "Wave 0 Design Tokens")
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
         :title (str heading " — " label)
         :body-items [(swatch-item skin (first token-swatches))
                      (swatch-item skin (nth token-swatches 3))
                      (swatch-item skin (nth token-swatches 6))]}])]))

(def ThemeShowcase
  "React component export displaying CSS custom property swatches."
  (bridge/reagent->react theme-showcase-view))

(def SkinShowcase
  "React component export comparing :tailwind-md3, :semantic-css, :unstyled."
  (bridge/reagent->react skin-showcase-view))
