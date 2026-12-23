---
name: cljs-components
description: >-
  Design, consume, extend, and test reusable Reagent and Re-frame UI
  components from davidpham87/cljs-components. Enforces 4-layer separation
  of headless behavior (.cljc), isolated Re-frame state, style-as-data open
  skins (:unstyled, :semantic-css, :tailwind-md3), draft/IME-safe text
  inputs, browser unit tests (:browser-test + Playwright), and Storybook
  (`@storybook/react-vite` via shadow-cljs `:esm`).
---
# cljs-components

Reusable Reagent + Re-frame component library built on Rich Hickey's
decomplected design principles.

## When to Activate

- Adding `cljs-components` to a new or existing ClojureScript project.
- Implementing, refactoring, or auditing components in `cljs-components`.
- Building accessible, IME-safe text inputs, textareas, or code inputs.
- Creating custom visual skins without modifying component behavior.
- Writing `.cljc` PBT tests, `:browser-test` specs, or Storybook stories.

## 1. Adding to a Future Project

Add the Git dependency (or `:local/root` during co-development) in the
host project's `deps.edn`:

```clojure
io.github.davidpham87/cljs-components
{:git/url "https://github.com/davidpham87/cljs-components"
 :git/sha "<pinned-sha>"}
```

Choose a styling mode in the host app:

- **`:unstyled`**: Load no CSS; style `[data-slot]` and `[data-state]`.
- **`:semantic-css`**: Include `tokens.css` and `semantic.css` (no
  Tailwind required).
- **`:tailwind-md3`**: Include `tokens.css` and add a Tailwind v4
  `@source` directive pointing at the library's `src/` directory.

## 2. Four-Layer Architecture Rules

1. **Headless (`headless/*.cljc`)**: Pure state machines, Malli open-map
   schemas, keyboard intents, ARIA attrs. Zero DOM, Reagent, Re-frame, or
   CSS imports.
2. **Re-frame (`rf/*.cljs`)**: Opt-in isolated slices keyed under
   `[:cljs-components/state instance-id]`. Effects strictly in `reg-fx`.
3. **Style (`style/*.cljc`, `theme.cljs`)**: Open multimethod
   `resolve-skin` returning `{:slot "static classes"}`. Tailwind v4 class
   names MUST be complete static string literals.
4. **UI (`ui/*.cljs`)**: Thin Reagent adapters combining headless attrs,
   resolved slots, and minimal browser lifecycle shims.

Every component supports BOTH:
- **Controlled Mode**: `:value` + `:on-change` (no Re-frame required).
- **Re-frame Mode**: `:rf/id` (isolated) or explicit `:rf/sub` /
  `:rf/event` vectors.

## 3. Customizing Styles (Open Extension)

Override individual slots at call sites without forking components:

```clojure
[ui/text-field
 {:input/id "search"
  :skin :tailwind-md3
  :slots {:input "font-mono tracking-tight"}
  :slot-mode :merge}]
```

Or register a new skin via `defmethod`:

```clojure
(defmethod style/resolve-skin [:my-app :text-field]
  [_ _ state]
  {:root    "my-field"
   :input   (if (:input/valid? state) "my-input" "my-input-err")
   :error   "my-error"})
```

## 4. Text Input Family Contract

All inputs (`text-input`, `text-field`, `textarea`, `code-input`) share
one pure `.cljc` state machine guaranteeing:

- **No caret jump**: Synchronous draft buffer + `reconcile-external`.
- **IME safety**: `composing?` gates parse/validate/commit until
  `compositionend`.
- **Draft vs Value**: `:input/draft` (DOM string) stays distinct from
  `:input/value` (parsed domain value) and `:input/committed-value`.
- **Policy-driven timing**: `:input/commit-on` (`#{:change :blur :enter
  :mod-enter}`), `:input/debounce-ms`, and `:input/validate-on`.
- **Keydown composition**: caller `:on-key-down` runs before internal
  IME-safe handling; calling `.preventDefault` intercepts internal commit
  or clear without overwriting the controller hook.
- **Open syntax dialects**: `syntax/normalize-format` and
  `syntax/tokenize-format` are both multimethods so host apps register
  extra dialects via `defmethod` without modifying core.
- **ARIA linkage**: Deterministic IDs connecting `<label for>`, `<input>`,
  helper text, and `role="alert"` error messages via `:aria-describedby`.
- **Wave 1 namespaces**: `cljs-components.headless.text-input`,
  `cljs-components.headless.syntax`, `cljs-components.rf.text-input`,
  `cljs-components.ui.text-input`, and `cljs-components.ui.code-input`.
- **Wave 2 namespaces**: `headless.{primitives,select,card,table}`,
  `rf.{select,card,table}`, and
  `ui.{button,badge,form,alert,progress,card,table,data-display,code-view}`.
- **Wave 3 namespaces**: `headless.{split-view,tabs,navigation,dialog}`,
  `rf.{split-view,tabs,navigation,dialog}`, and
  `ui.{layout,split-view,tabs,sidebar,navigation,dialog}`.
- **Wave 4 namespaces**: `headless.{controls,edn-inspector,overlay}`,
  `util.async-buffer`, `rf.{controls,overlay}`, and
  `ui.{controls,inspector,overlay}`.

## 5. Verification Checklist

Before finishing any component change:

1. **AST & line limits**: Functions `<= 20` lines, files `<= 500` lines,
   Markdown/ASCII wireframes `<= 80` chars/line, formatted with `cljfmt`.
2. **Simplicity Score**: Verify `>= 80/100` across state/time, data/code,
   I/O vs pure logic, mechanism vs policy, and module decoupling.
3. **Pure PBT**: Run `clojure.test.check` + `malli.generator` specs on
   `.cljc` transitions and skin resolvers (`npm run test:cljc`).
4. **Browser Unit Tests**: Run `npm run test:browser` in headless
   Playwright Chromium covering caret, IME, focus, ARIA, and skins.
5. **Storybook**: Export the component via `storybook/bridge.cljs`, add a
   CSF3 story under `stories/`, and verify `npm run storybook:build` plus
   `node scripts/verify-storybook.mjs`.

## Key Repo Paths

- `docs/design/README.md` — Design index and roadmap.
- `docs/design/00-hammock-and-constraints.md` — Audited facts & limits.
- `docs/design/01-architecture-behavior-style.md` — 4-layer contract.
- `docs/design/02-text-input-design.md` — Flagship text input spec.
- `docs/design/03-component-inventory-and-roadmap.md` — Wave roadmap.
- `docs/design/04-testing-sketchbook-and-packaging.md` — Tests & Storybook.
- `AGENTS.md` — Repo-level instructions for coding agents.
