import React, { useEffect } from "react";
import "../public/css/app.css";
import { applyTheme } from "../target/storybook-cljs/stories.js";

export const globalTypes = {
  skin: {
    description: "Active cljs-components skin",
    toolbar: {
      title: "Skin",
      items: [
        { value: "tailwind-md3", title: "Tailwind MD3" },
        { value: "semantic-css", title: "Semantic CSS" },
        { value: "unstyled", title: "Unstyled" },
      ],
      dynamicTitle: true,
    },
  },
  theme: {
    description: "Active color palette",
    toolbar: {
      title: "Theme",
      items: [
        { value: "system", title: "System" },
        { value: "light", title: "Light" },
        { value: "dark", title: "Dark" },
        { value: "paper", title: "Paper" },
        { value: "zenburn", title: "Zenburn" },
        { value: "nord", title: "Nord" },
        { value: "nord-light", title: "Nord Light" },
        { value: "solarized-dark", title: "Solarized Dark" },
        { value: "solarized-light", title: "Solarized Light" },
        { value: "material-ui", title: "Material UI" },
        { value: "zerodark", title: "Zerodark" },
        { value: "gruvbox", title: "Gruvbox" },
        { value: "catppuccin", title: "Catppuccin" },
      ],
      dynamicTitle: true,
    },
  },
};

export const initialGlobals = {
  skin: "tailwind-md3",
  theme: "system",
};

const withThemeAndSkin = (Story, context) => {
  const themeId = context.globals.theme || "system";
  const skinId = context.globals.skin || "tailwind-md3";
  useEffect(() => {
    applyTheme(themeId);
  }, [themeId]);
  return (
    <div style={{ padding: "20px" }}>
      <Story args={{ ...context.args, skin: context.args.skin || skinId }} />
    </div>
  );
};

export const decorators = [withThemeAndSkin];

export const parameters = {
  options: {
    storySort: {
      order: [
        "Foundation",
        "Actions",
        "Inputs",
        ["Text Inputs", "State Sync Demo", "Code Editor", "Form & Controls",
         "Rich Controls & Nav"],
        "Forms",
        ["Selection & Utilities", "Skin Parity"],
        "Navigation",
        ["Tabs & Nav Tabs", "Sidebar", "Top Bar & Drawer"],
        "Layout",
        ["Containers & Headers", "Split View", "Fullscreen Overlay"],
        "Overlays",
        ["Modal Dialog", "Menus & Popovers"],
        "Feedback",
        "Data Display",
        ["Cards & Table", "Code & EDN Inspector",
         "Virtual, Diff & KPI", "Parity"],
        "Widgets",
        ["Command, Date & Tree", "Skin Parity"],
        "Interaction",
        ["Toolbar & Forms"],
        "Workbench",
      ],
    },
  },
};
