# cljs-components

**[Live Storybook](https://davidpham87.github.io/cljs-components/)** — browse
all 74 components across `:tailwind-md3`, `:semantic-css`, and `:unstyled`.

Reusable Reagent 2 + Re-frame 1.4 UI component library built with strict
separation of pure headless behavior (`.cljc`), isolated Re-frame state,
open style-as-data skins, and thin Reagent adapters.

## Architecture

- **Layer 1 (`src/cljs_components/headless/*.cljc`)**: Pure state machines,
  Malli open-map schemas, keyboard intents, and WAI-ARIA attributes.
- **Layer 2 (`src/cljs_components/rf/*.cljs`, `theme.cljs`)**: Opt-in
  Re-frame events, subscriptions, and effects under
  `[:cljs-components/state instance-id]`.
- **Layer 3 (`src/cljs_components/style/*.cljc`, `theme/palettes.cljc`)**:
  Open `defmulti resolve-skin` with `:unstyled`, `:semantic-css`, and
  `:tailwind-md3` built-in skins.
- **Layer 4 (`src/cljs_components/ui/*.cljs`)**: Thin Reagent adapters
  exposing semantic `data-slot` and `data-state` hooks.

## Quickstart

```sh
npm install
npm run test:cljc        # JVM .cljc unit & test.check PBT suite
npm run test:browser     # shadow-cljs :browser-test + Playwright Chromium
npm run storybook        # Storybook 11 (React + Vite) over ESM bridge
npm run storybook:build  # Static Storybook build -> target/storybook-static
```

## Documentation

- [docs/design/README.md](docs/design/README.md) — Design & wave roadmap.
- [docs/clojure.md](docs/clojure.md) — Rich Hickey design philosophy.
- [AGENTS.md](AGENTS.md) — Repository rules for coding agents.
- [skills/cljs-components/SKILL.md](skills/cljs-components/SKILL.md) —
  Reusable Antigravity skill for consuming and extending the library.

## License

See [LICENSE](LICENSE).
