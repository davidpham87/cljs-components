# 00: Hammock Design Brief & Constraints

This document captures the problem space, audited facts across the sibling
repositories, evaluated alternatives, and non-negotiable constraints for
`cljs-components`, following [../clojure.md](../clojure.md).

## 1. Problem Statement

Four sibling ClojureScript projects (`easy-cv`, `bb-web-ds-tools`,
`cljs-threejs-discovery`, and `regal-fitter`) independently reimplement the
same core UI primitives (inputs, textareas, code editors, buttons, tabs,
cards, tables, layouts, navigation chrome, and parameter controls).

Every copy-paste iteration drags along four tangled defects:

1. **Behavior complected with styling**: Hardcoded Tailwind v4 utility classes
   or bespoke semantic CSS class names are embedded directly inside render
   functions, making components unusable across styled and unstyled apps.
2. **State complected with components**: Module-global Reagent atoms (such as
   `split-state`), hardcoded Reitit route tables, and fixed `app-db` keys
   prevent safe reuse across multiple instances or host apps.
3. **Under-engineered text inputs**: Wrapping `<input>` with async
   `rf/dispatch` causes mid-string caret jumps, ignores IME composition
   (`compositionstart`/`compositionend`), conflates raw draft strings with
   parsed domain values, and lacks declarative commit/validation timing.
4. **Missing browser feedback loop**: Node-only tests cannot verify caret
   retention, IME events, focus restoration, or computed CSS variables, and
   there is no isolated Sketchbook to browse states and skins side by side.

## 2. Audited Facts

Direct inspection of the four source repositories and this template repo
established the following baseline:

- **`cljs-components` baseline**:
  - `deps.edn` currently carries unused backend template dependencies
    (`http-kit`, `org.babashka/json`, `djblue/portal`, `honeysql`,
    `camel-snake-kebab`). Root `:paths` is `["src"]` and contains only the
    template stub `example.core`.
  - `:cljs` alias pins `reagent/reagent 2.0.1` and `re-frame/re-frame 1.4.7`.
  - `package.json` pins `react ^19.2.0`, `react-dom ^19.2.0`, and
    `shadow-cljs ^3.3.2`.
  - `.github/workflows/ci.yml` runs `clojure -X:test` and
    `clojure -M:shadow-cljs compile app`.
- **`easy-cv` (`src/easy_cv/ui/`)**:
  - Rich MD3 Tailwind v4 primitives in `common.cljs`, `layout.cljs`,
    `navigation.cljs`, `editor.cljs`, and `code_colors.cljs`.
  - Proven CSS-var theming in `theme.cljs` (12 Portal-color themes +
    `:system`, `oklab` `color-mix` MD3 derivations, `localStorage` sync).
  - Static Tailwind v4 class maps in `styles.cljc` with Malli schemas.
  - Self-contained Playwright E2E runner in `test/e2e/support.cljs`.
  - Known flaws: `split-state` is a module-global atom; `nav-items` and
    `rfe/href` are hardcoded; `input`/`textarea` fire async `rf/dispatch`
    without IME or draft buffering.
- **`bb-web-ds-tools` (`src/bb_web_ds_tools/components/`)**:
  - Origin of `common.cljs`, `layout.cljs`, `tabs.cljs`, `navigation.cljs`,
    `layout/tool_view.cljs`, `workspace_shell.cljs`, and `async_buffer.cljs`.
  - `editor.cljs` introduces `reconcile-prop-update` (good pattern to
    generalize), though tightly bound to Monaco.
  - `navigation.cljs` uses native Popover API and hardcoded wiki URLs.
- **`cljs-threejs-discovery` (`src/discovery/ui/`)**:
  - Pure semantic-CSS (non-Tailwind!) data-driven controls in `controls.cljs`
    (`:range`, `:toggle`, `:choice` specs).
  - Accessible `sidebar.cljs` (`<ol>` + `aria-current="page"`),
    `code_view.cljs` token renderer, `guide_panel.cljs` WAI-ARIA tablist with
    bounded EDN inspector, and `fullscreen_overlay.cljs`.
- **`regal-fitter` (`src/app/components/`)**:
  - Lightweight Tailwind primitives: `alert.cljs`, `card.cljs`,
    `progress.cljs`, `section.cljs`, `table.cljs`, `tabs.cljs`, `editor.cljs`.
  - `tabs.cljs` demonstrates Re-frame keyed tab state under `:active-tabs`.

## 3. Alternatives Considered

### 3.1 Library Architecture

1. **Monolithic Tailwind-coupled component wrappers**:
   Copy `easy-cv/ui/components/*` verbatim into `cljs-components`.
   *Rejected*: Breaks non-Tailwind consumers like `cljs-threejs-discovery`
   and traps behavior inside Tailwind class strings.
2. **Thin wrappers around a JS/CSS component library**:
   Wrap React UI kits (e.g., Radix/MUI/Shadcn) in Reagent.
   *Rejected*: Loses open EDN maps, Malli schemas, pure `.cljc` PBT, and
   adds heavy npm maintenance across React 18/19 consumers.
3. **4-Layer Decomplected Architecture (CHOSEN)**:
   Separate pure `.cljc` headless behavior, optional isolated Re-frame
   slices, style-as-data open skins (`defmulti`), and thin Reagent adapters.
   Works with Tailwind v4, plain CSS, or completely unstyled hosts.

### 3.2 Component Explorer (Storybook)

1. **Storybook 11 (`@storybook/react-vite` + shadow-cljs `:esm`) (CHOSEN)**:
   Per project decision, use the industry standard for React components.
   Shadow-cljs compiles Reagent components to ESM (`target/storybook-cljs/`),
   bridged via `reagent.core/reactify-component` so CSF3 stories, controls,
   and toolbar decorators (`skin` + `theme`) work natively with React 19.
2. **Self-hosted Reagent Sketchbook**:
   *Superseded*: Less extra tooling, but loses standard React CSF3 ecosystem,
   addon compatibility, and familiar Storybook UX for collaborators.
3. **`no.cjohansen/portfolio`**:
   Strong ClojureScript alternative for REPL-first iframe scenes. Can still
   consume the same pure components later if needed.

### 3.3 Browser Unit Testing

1. **`:node-test` only**:
   *Rejected*: Cannot verify DOM caret (`selectionStart`/`selectionEnd`),
   `CompositionEvent` IME sequences, native `<dialog>` focus traps, or
   computed CSS custom properties.
2. **Karma + browser launcher**:
   *Rejected*: Deprecated, slow, and overly complex configuration.
3. **Shadow-cljs `:browser-test` + Playwright Chromium (CHOSEN)**:
   Fast real-browser unit testing using the exact Playwright pattern already
   proven in `easy-cv`, plus an interactive dev URL for manual debugging.

## 4. Hard Constraints & Invariants

Every PR, module, and commit in `cljs-components` must satisfy these rules:

1. **Simplicity Score Gate (`>= 80/100`)**:
   Audited across 5 un-complected dimensions: state/time separation,
   data/behavior decoupling, I/O vs pure logic, mechanism vs policy, and
   module decoupling. Flag and eliminate complected braids.
2. **Readability & AST Limits**:
   - Maximum **20 lines** per function (`defn`, `defn-`, `fn`, `defmethod`).
   - Maximum **500 lines** per source file/namespace.
   - Anti-golfing: no packed multi-form one-liners.
   - Format with `cljfmt` and check with `clj-kondo` when available.
   - Soft/doc limit: **80 characters per line** (strict in Markdown docs).
3. **Open Maps & Non-Breaking Accretion**:
   Use namespaced keys (`:input/*`, `:skin/*`, `:rf/*`, `:tab/*`,
   `:control/*`, `:sketch/*`). Never reject unknown keys. Evolve by adding
   optional keys and `defmethod` dispatches, never breaking existing callers.
4. **Schemas a la Carte & Generative PBT**:
   Define Malli open-map schemas at module boundaries and verify invariants
   with `clojure.test.check` and `malli.generator` in `.cljc` tests.
5. **Accessibility Baseline (WCAG 2.2 AA)**:
   - Follow WAI-ARIA APG keyboard contracts (roving `tab-index`, arrows,
     `Home`/`End`, `Escape` handling).
   - Use native HTML semantics (`<button>`, `<label>`, `<dialog>`, Popover).
   - Support `:focus-visible`, `forced-colors: active`,
     `prefers-reduced-motion`, and 44px touch targets on `pointer: coarse`.
6. **Runtime Compatibility**:
   Primary target is Reagent `2.0.1` / React `19` / Re-frame `1.4.7`. Avoid
   React-19-only internals where straightforward so React 18 consumers
   remain compatible.
7. **Zero Domain Leakage**:
   No CV, Three.js, DataScript, VFS, SQLite, LaTeX, or Reitit routing logic
   inside `cljs-components`. Host apps pass plain data (`:href`, callbacks,
   tokenizers, and Re-frame event vectors).
8. **Zero Heavy Editor Bundles**:
   Core `src/` has zero Monaco or CodeMirror dependencies. Optional heavy
   editors plug in externally via `defmethod`.
