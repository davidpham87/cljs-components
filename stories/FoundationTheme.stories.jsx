import React from "react";
import {
  CustomSkinStory,
  PaletteGridStory,
  SkinShowcase,
  SlotOverrideStory,
  ThemeShowcase,
  TokenCategoriesStory,
} from "../target/storybook-cljs/stories.js";

export default {
  title: "Foundation/Theme & Skins",
  component: ThemeShowcase,
  argTypes: {
    skin: {
      control: "select",
      options: ["tailwind-md3", "semantic-css", "unstyled"],
    },
    title: { control: "text" },
  },
};

export const ThemePalette = {
  args: { title: "Design Tokens & Palettes" },
  parameters: {
    docs: {
      description: {
        story: `Displays core \`--cc-*\` design tokens for the active theme.

\`\`\`clojure
(require '[cljs-components.theme :as theme])

;; Apply a built-in palette (non-persisted):
(theme/apply-theme-fx!
  {:theme/id :nord
   :theme/persist? false})

;; Or dispatch via Re-frame (persists to localStorage):
(rf/dispatch [::theme/set :catppuccin])
\`\`\``,
      },
    },
  },
};

export const SkinComparison = {
  render: (args) => <SkinShowcase {...args} />,
  args: { title: "Open Skin Parity" },
  parameters: {
    docs: {
      description: {
        story: `Compares all three built-in skins side by side.

\`\`\`clojure
(require '[cljs-components.style.core :as style])

;; Resolve slot class map for any built-in skin:
(style/resolve-slots {:skin :tailwind-md3} :surface {})
(style/resolve-slots {:skin :semantic-css} :surface {})
(style/resolve-slots {:skin :unstyled} :surface {})
\`\`\``,
      },
    },
  },
};

export const AllPalettesGrid = {
  render: (args) => <PaletteGridStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: `Compares all 12 Portal-compatible presets in
\`cljs-components.theme.palettes/theme-presets\`.

\`\`\`clojure
(require '[cljs-components.theme.palettes :as palettes])

(palettes/palette-by-id :solarized-dark false)
(palettes/derive-cc-vars
  (palettes/palette-by-id :gruvbox true))
\`\`\``,
      },
    },
  },
};

export const TokenCategories = {
  render: (args) => <TokenCategoriesStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: `Lists every color custom property from \`tokens.css\`,
grouped by Surfaces, Text, Accents, Borders, Status, and Syntax.

\`\`\`clojure
;; Motion token defined in tokens.css:
;; --cc-ease-standard: cubic-bezier(0.2, 0, 0, 1);
;; Note: tokens.css defines no typography or radii vars.
\`\`\``,
      },
    },
  },
};

export const CustomSkinRegistration = {
  render: (args) => <CustomSkinStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: `Registers an open custom skin (\`:sb-custom-demo\`) using
\`defmethod style/resolve-skin\` without editing library source.

\`\`\`clojure
(defmethod style/resolve-skin [:my-skin :text-field]
  [_ _ state]
  {:root "flex flex-col gap-1"
   :control (if (false? (:input/valid? state))
              "border-2 border-red-500 rounded-full px-3"
              "border-2 border-amber-500 rounded-full px-3")
   :input "bg-transparent outline-none"})

[ui/text-field {:skin :my-skin :input/label "Email"}]
\`\`\``,
      },
    },
  },
};

export const SlotOverrideModes = {
  render: (args) => <SlotOverrideStory {...args} />,
  parameters: {
    docs: {
      description: {
        story: `Demonstrates \`:slots\` with \`:slot-mode :merge\` (default,
appends classes) versus \`:slot-mode :replace\` (replaces listed keys
only; unlisted keys retain base skin classes).

\`\`\`clojure
[ui/text-field
 {:skin :tailwind-md3
  :slot-mode :merge
  :slots {:control "ring-2 ring-emerald-500/40"}}]

[ui/text-field
 {:skin :tailwind-md3
  :slot-mode :replace
  :slots {:control "border-b-2 border-rose-500 px-1"}}]
\`\`\``,
      },
    },
  },
};
