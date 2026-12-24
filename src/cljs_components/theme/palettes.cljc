(ns cljs-components.theme.palettes
  "Pure Portal-compatible color palettes and CSS custom property derivation."
  (:require [malli.core :as m]))

(def HexColor
  "Malli schema for a 6-digit hex color string."
  [:and :string [:re #"^#[0-9a-fA-F]{6}$"]])

(def PaletteMap
  "Open Malli schema for a theme palette using Portal color keys."
  [:map {:closed false}
   [:portal.colors/text HexColor]
   [:portal.colors/background HexColor]
   [:portal.colors/background2 HexColor]
   [:portal.colors/boolean HexColor]
   [:portal.colors/keyword HexColor]
   [:portal.colors/namespace HexColor]
   [:portal.colors/tag HexColor]
   [:portal.colors/symbol HexColor]
   [:portal.colors/number HexColor]
   [:portal.colors/uri HexColor]
   [:portal.colors/border HexColor]
   [:portal.colors/exception HexColor]])

(def ThemeConfig
  "Open Malli schema for theme selection and FX payloads."
  [:map {:closed false}
   [:theme/id :keyword]
   [:theme/effective-id {:optional true} :keyword]
   [:theme/scheme {:optional true} [:enum :light :dark :system]]
   [:theme/persist? {:optional true} :boolean]
   [:theme/storage-key {:optional true} :string]])

(def theme-presets
  "Built-in chrome palettes (12 themes preserving Portal color keys)."
  {:light
   {:portal.colors/text "#0f172a"
    :portal.colors/background "#f8fafc"
    :portal.colors/background2 "#ffffff"
    :portal.colors/boolean "#2563eb"
    :portal.colors/keyword "#1d4ed8"
    :portal.colors/namespace "#64748b"
    :portal.colors/tag "#1e40af"
    :portal.colors/symbol "#334155"
    :portal.colors/number "#7c3aed"
    :portal.colors/uri "#b91c1c"
    :portal.colors/border "#cbd5e1"
    :portal.colors/border-default "#718096"
    :portal.colors/exception "#dc2626"}
   :dark
   {:portal.colors/text "#d8dee9"
    :portal.colors/background "#2e3440"
    :portal.colors/background2 "#272c36"
    :portal.colors/boolean "#5e81ac"
    :portal.colors/on-primary "#0b0e14"
    :portal.colors/keyword "#81a1c1"
    :portal.colors/namespace "#8fbcbb"
    :portal.colors/tag "#ebcb8b"
    :portal.colors/symbol "#cbd5e1"
    :portal.colors/number "#b48ead"
    :portal.colors/uri "#d08770"
    :portal.colors/border "#4c566a"
    :portal.colors/exception "#bf616a"}
   :paper
   {:portal.colors/text "#1c1917"
    :portal.colors/background "#fdf6e3"
    :portal.colors/background2 "#f5edd6"
    :portal.colors/boolean "#268bd2"
    :portal.colors/keyword "#1d6fa5"
    :portal.colors/namespace "#57534e"
    :portal.colors/tag "#b58900"
    :portal.colors/symbol "#44403c"
    :portal.colors/number "#a16207"
    :portal.colors/uri "#cb4b16"
    :portal.colors/border "#d6ccb4"
    :portal.colors/exception "#dc322f"}
   :zenburn
   {:portal.colors/text "#dcdccc"
    :portal.colors/background "#383838"
    :portal.colors/background2 "#303030"
    :portal.colors/boolean "#bfebbf"
    :portal.colors/string "#cc9393"
    :portal.colors/keyword "#afd8af"
    :portal.colors/namespace "#9ab8b8"
    :portal.colors/tag "#f0dfaf"
    :portal.colors/symbol "#dcdccc"
    :portal.colors/number "#8cd0d3"
    :portal.colors/uri "#dfaf8f"
    :portal.colors/border "#4f4f4f"
    :portal.colors/exception "#cc9393"}
   :nord
   {:portal.colors/text "#d8dee9"
    :portal.colors/background "#2e3440"
    :portal.colors/background2 "#272c36"
    :portal.colors/boolean "#5e81ac"
    :portal.colors/on-primary "#0b0e14"
    :portal.colors/string "#a3be8c"
    :portal.colors/keyword "#5e81ac"
    :portal.colors/namespace "#8fbcbb"
    :portal.colors/tag "#ebcb8b"
    :portal.colors/symbol "#d8dee9"
    :portal.colors/number "#b48ead"
    :portal.colors/uri "#d08770"
    :portal.colors/border "#4c566a"
    :portal.colors/exception "#bf616a"}
   :nord-light
   {:portal.colors/text "#4c566a"
    :portal.colors/background "#ffffff"
    :portal.colors/background2 "#eceff4"
    :portal.colors/boolean "#5e81ac"
    :portal.colors/string "#a3be8c"
    :portal.colors/keyword "#5e81ac"
    :portal.colors/namespace "#4c6473"
    :portal.colors/tag "#8a5a10"
    :portal.colors/symbol "#4c566a"
    :portal.colors/number "#b48ead"
    :portal.colors/uri "#d08770"
    :portal.colors/border "#d8dee9"
    :portal.colors/exception "#bf616a"}
   :solarized-dark
   {:portal.colors/text "#93a1a1"
    :portal.colors/background "#073642"
    :portal.colors/background2 "#002b36"
    :portal.colors/boolean "#268bd2"
    :portal.colors/on-primary "#00141a"
    :portal.colors/string "#859900"
    :portal.colors/keyword "#268bd2"
    :portal.colors/namespace "#2aa198"
    :portal.colors/tag "#b58900"
    :portal.colors/symbol "#93a1a1"
    :portal.colors/number "#d33682"
    :portal.colors/uri "#cb4b16"
    :portal.colors/border "#586e75"
    :portal.colors/exception "#dc322f"}
   :solarized-light
   {:portal.colors/text "#50656c"
    :portal.colors/background "#fdf6e3"
    :portal.colors/background2 "#eee8d5"
    :portal.colors/boolean "#268bd2"
    :portal.colors/string "#859900"
    :portal.colors/keyword "#268bd2"
    :portal.colors/namespace "#2aa198"
    :portal.colors/tag "#b58900"
    :portal.colors/symbol "#50656c"
    :portal.colors/number "#d33682"
    :portal.colors/uri "#cb4b16"
    :portal.colors/border "#d2cdbb"
    :portal.colors/exception "#dc322f"}
   :material-ui
   {:portal.colors/text "#d8dee9"
    :portal.colors/background "#2c2d3b"
    :portal.colors/background2 "#21232f"
    :portal.colors/boolean "#5e81ac"
    :portal.colors/string "#c3e887"
    :portal.colors/keyword "#c792ea"
    :portal.colors/namespace "#ffb563"
    :portal.colors/tag "#ebcb8b"
    :portal.colors/symbol "#92bdec"
    :portal.colors/number "#f77669"
    :portal.colors/uri "#d08770"
    :portal.colors/border "#797979"
    :portal.colors/exception "#bf616a"}
   :zerodark
   {:portal.colors/text "#abb2bf"
    :portal.colors/background "#282c34"
    :portal.colors/background2 "#22252c"
    :portal.colors/boolean "#da8548"
    :portal.colors/string "#98be65"
    :portal.colors/keyword "#61afef"
    :portal.colors/namespace "#61afef"
    :portal.colors/tag "#ccd4e3"
    :portal.colors/symbol "#abb2bf"
    :portal.colors/number "#da8548"
    :portal.colors/uri "#da8548"
    :portal.colors/border "#4c566a"
    :portal.colors/exception "#ff6c6b"}
   :gruvbox
   {:portal.colors/text "#ebdbb2"
    :portal.colors/background "#282828"
    :portal.colors/background2 "#1e1e1e"
    :portal.colors/boolean "#d3869b"
    :portal.colors/string "#b8bb26"
    :portal.colors/keyword "#d3869b"
    :portal.colors/namespace "#fabd2f"
    :portal.colors/tag "#ebdbb2"
    :portal.colors/symbol "#ebdbb2"
    :portal.colors/number "#d3869b"
    :portal.colors/uri "#da8548"
    :portal.colors/border "#504945"
    :portal.colors/exception "#fb4934"}
   :catppuccin
   {:portal.colors/text "#cdd6f4"
    :portal.colors/background "#1e1e2e"
    :portal.colors/background2 "#181825"
    :portal.colors/boolean "#a6e3a1"
    :portal.colors/string "#f38ba8"
    :portal.colors/keyword "#a6e3a1"
    :portal.colors/namespace "#74c7ec"
    :portal.colors/tag "#f9e2af"
    :portal.colors/symbol "#cdd6f4"
    :portal.colors/number "#89dceb"
    :portal.colors/uri "#fab387"
    :portal.colors/border "#313244"
    :portal.colors/exception "#f38ba8"}})

(def theme-catalog
  "Ordered catalog of built-in themes including :system."
  [{:theme/key :system :theme/label "System" :theme/scheme :system}
   {:theme/key :light :theme/label "Light" :theme/quick? true
    :theme/scheme :light}
   {:theme/key :dark :theme/label "Dark" :theme/quick? true
    :theme/scheme :dark}
   {:theme/key :paper :theme/label "Paper" :theme/quick? true
    :theme/scheme :light}
   {:theme/key :zenburn :theme/label "Zenburn" :theme/quick? true
    :theme/scheme :dark}
   {:theme/key :nord :theme/label "Nord" :theme/scheme :dark}
   {:theme/key :nord-light :theme/label "Nord Light" :theme/scheme :light}
   {:theme/key :solarized-dark :theme/label "Solarized Dark"
    :theme/scheme :dark}
   {:theme/key :solarized-light :theme/label "Solarized Light"
    :theme/scheme :light}
   {:theme/key :material-ui :theme/label "Material UI" :theme/scheme :dark}
   {:theme/key :zerodark :theme/label "Zerodark" :theme/scheme :dark}
   {:theme/key :gruvbox :theme/label "Gruvbox" :theme/scheme :dark}
   {:theme/key :catppuccin :theme/label "Catppuccin" :theme/scheme :dark}])

(defonce custom-palettes
  (atom {}))

(defn valid-palette?
  "Validates a palette map against PaletteMap."
  [palette]
  (m/validate PaletteMap palette))

(defn all-presets
  "Returns merged map of built-in theme-presets and registered custom ones."
  []
  (into theme-presets (for [[k v] @custom-palettes] [k (:palette v)])))

(defn register-palette!
  "Registers a validated custom palette under theme-key.
  Optional opts map accepts :label and :scheme (:light or :dark)."
  ([theme-key palette]
   (register-palette! theme-key palette {}))
  ([theme-key palette {:keys [label scheme]}]
   (when-not (valid-palette? palette)
     (throw (ex-info "Invalid palette map"
                     {:theme/key theme-key :palette palette})))
   (swap! custom-palettes assoc theme-key
          {:palette palette
           :theme/label (or label (name theme-key))
           :theme/scheme (or scheme :light)})
   theme-key))

(defn valid-theme-key?
  "True when theme-key is :system, built-in, or a registered custom palette."
  [theme-key]
  (or (= theme-key :system)
      (contains? theme-presets theme-key)
      (contains? @custom-palettes theme-key)))

(defn theme-scheme
  "Returns :light, :dark, or :system for theme-key."
  [theme-key]
  (or (some (fn [{k :theme/key :theme/keys [scheme]}]
              (when (= k theme-key) scheme))
            theme-catalog)
      (get-in @custom-palettes [theme-key :theme/scheme])
      :light))

(defn color-scheme-value
  "Maps a theme key to its CSS color-scheme / meta content string."
  [theme-key]
  (case (theme-scheme theme-key)
    :dark "dark"
    :system "light dark"
    "light"))

(defn resolve-theme-key
  "Resolves :system using prefers-dark?; defaults unknown keys to :light."
  [theme-key prefers-dark?]
  (cond
    (= theme-key :system) (if prefers-dark? :dark :light)
    (contains? theme-presets theme-key) theme-key
    (contains? @custom-palettes theme-key) theme-key
    :else :light))

(defn palette-by-id
  "Returns the palette map for theme-key, resolving :system."
  [theme-key prefers-dark?]
  (let [resolved (resolve-theme-key theme-key prefers-dark?)]
    (or (get theme-presets resolved)
        (get-in @custom-palettes [resolved :palette])
        (:light theme-presets))))

(defn- mix-oklab
  [a pct b]
  (str "color-mix(in oklab, " a " " pct "%, " b ")"))

(defn- syntax-vars
  [{:portal.colors/keys [keyword string uri number boolean tag namespace
                         symbol border]}]
  {"--syntax-keyword" keyword
   "--syntax-key" (or tag keyword)
   "--syntax-string" (or string uri)
   "--syntax-number" number
   "--syntax-boolean" boolean
   "--syntax-comment" (or namespace border)
   "--syntax-tag" (or uri tag boolean)
   "--syntax-bracket" (or namespace symbol)})

(defn- md-surface-vars
  [{:portal.colors/keys [background background2 boolean namespace text border
                         border-default on-primary]}]
  (let [bg2 (or background2 background)
        ns-col (or namespace boolean)
        outline (or border-default border)]
    {"--md-surface" background
     "--md-surface-container" bg2
     "--md-surface-container-high" (mix-oklab bg2 88 (str boolean " 12%"))
     "--md-primary" boolean
     "--md-on-primary" (or on-primary background)
     "--md-secondary-container" (mix-oklab bg2 82 (str ns-col " 18%"))
     "--md-on-secondary-container" text
     "--md-outline" outline
     "--md-outline-variant" (mix-oklab border 65 "transparent")
     "--md-state-hover" (mix-oklab text 8 "transparent")}))

(defn- legacy-alias-vars
  [{:portal.colors/keys [background background2 boolean text border
                         border-default exception symbol tag]}]
  {"--bg-page" background
   "--bg-card" (or background2 background)
   "--text-primary" text
   "--text-secondary" (or symbol text)
   "--text-accent" (or tag boolean)
   "--border-default" (or border-default border)
   "--border-subtle" border
   "--text-danger" exception})

(defn- cc-surface-vars
  [{:portal.colors/keys [background background2 boolean namespace text border
                         border-default on-primary]}]
  (let [bg2 (or background2 background)
        ns-col (or namespace boolean)]
    {"--cc-bg-page" background
     "--cc-surface" bg2
     "--cc-surface-high" (mix-oklab bg2 88 (str boolean " 12%"))
     "--cc-primary" boolean
     "--cc-on-primary" (or on-primary background)
     "--cc-secondary-container" (mix-oklab bg2 82 (str ns-col " 18%"))
     "--cc-on-secondary" text
     "--cc-border" (or border-default border)
     "--cc-border-subtle" (mix-oklab border 65 "transparent")}))

(defn- cc-text-vars
  [{:portal.colors/keys [boolean text symbol exception tag]}]
  {"--cc-text-primary" text
   "--cc-text-secondary" (or symbol text)
   "--cc-text-accent" (or tag boolean)
   "--cc-danger" exception
   "--cc-focus-ring" boolean
   "--cc-state-hover" (mix-oklab text 8 "transparent")})

(defn- cc-status-vars
  [{:portal.colors/keys [background background2 boolean string namespace
                         tag uri exception]}]
  (let [bg2 (or background2 background)
        ok-col (or string namespace boolean)
        warn-col (or tag uri boolean)]
    {"--cc-input-bg" bg2
     "--cc-error-bg" (mix-oklab bg2 86 (str exception " 14%"))
     "--cc-info" boolean
     "--cc-info-bg" (mix-oklab bg2 86 (str boolean " 14%"))
     "--cc-success" ok-col
     "--cc-success-bg" (mix-oklab bg2 86 (str ok-col " 14%"))
     "--cc-warning" warn-col
     "--cc-warning-bg" (mix-oklab bg2 86 (str warn-col " 14%"))
     "--cc-ease-standard" "cubic-bezier(0.2, 0, 0, 1)"}))

(defn derive-cc-vars
  "Maps a Portal-keyed palette to --cc-*, --md-*, and --syntax-* CSS vars."
  [palette]
  (merge (syntax-vars palette)
         (md-surface-vars palette)
         (legacy-alias-vars palette)
         (cc-surface-vars palette)
         (cc-text-vars palette)
         (cc-status-vars palette)))
