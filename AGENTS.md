# AGENTS.md — cljs-components

Repository rules for coding agents working in `cljs-components`. Read
[docs/clojure.md](docs/clojure.md) and
[docs/design/README.md](docs/design/README.md) before modifying code.

## 1. Architecture & Layer Separation

Every component MUST respect the 4-layer unidirectional design:

1. **Layer 1 (`src/cljs_components/headless/*.cljc`)**:
   Pure state machines, Malli open-map schemas, keyboard intents, and
   WAI-ARIA attribute builders. Zero DOM, Reagent, Re-frame, or CSS deps.
   Reuse `headless.roving` for roving-focus keyboard navigation.
2. **Layer 2 (`src/cljs_components/rf/*.cljs`)**:
   Opt-in Re-frame events, subs, and `reg-fx` handlers. All library state
   lives under `[:cljs-components/state instance-id]`. No global collisions.
3. **Layer 3 (`src/cljs_components/style/*.cljc`, `theme.cljs`)**:
   Style-as-data via `defmulti resolve-skin`. Ship `:unstyled`,
   `:semantic-css`, and standalone `:tailwind-md3` (zero `.cc-*` class
   leaks; requires only `tokens.css` + `@source`). Tailwind v4 utility
   classes MUST be complete static string literals (no `(str "bg-" color)`).
4. **Layer 4 (`src/cljs_components/ui/*.cljs`)**:
   Thin Reagent adapters wiring headless attrs + resolved skin slots +
   minimal browser lifecycle hooks (`util.dom`). Expose `data-slot` and
   `data-state`.

Stateful components work in **Controlled Mode** (`:value` / `:on-change`)
and **Re-frame Mode** (`:rf/id`). Optional custom `:rf/sub` (raw value or
state map) is implemented on `text-input`; `:rf/event` is wired directly
on `text-input`, `form`, `file-upload`, `popover`, `combobox`, and
`inline-edit` (and forwarded by `rf/*` slices). (`rf.select` -> `ui.form`.)

## 2. Hard Engineering Constraints

- **Simplicity Score Gate**: Target `>= 80/100` across state/time,
  data/behavior, I/O vs pure logic, mechanism vs policy, and module
  decoupling.
- **AST & Readability Limits**:
  - Max **20 lines** per function (`defn`, `defn-`, `fn`, `defmethod`).
  - Max **500 lines** per source file.
  - Anti-golfing: no packed multi-form one-liners.
  - Format with `cljfmt` and lint with `clj-kondo` when available.
  - Max **80 characters per line** (strict in Markdown and ASCII diagrams).
- **Open Maps & Accretion**: Use namespaced keys, never reject unknown
  keys, and evolve contracts by adding optional keys or `defmethod` cases.
- **Zero Domain Leakage**: No CV, Three.js, DataScript, VFS, SQLite,
  Reitit, Monaco, or CodeMirror dependencies inside core `src/`.

## 3. Text Input Invariants

All text input components (`text-input`, `text-field`, `textarea`,
`code-input`) MUST preserve:

- No mid-string caret jump under async Re-frame dispatch.
- Full IME safety (`compositionstart` / `compositionend` gate parse,
  validate, and commit until composition completes).
- Separation of `:input/draft` (DOM string) from `:input/value` (parsed
  domain value) and `:input/committed-value`.
- Data-driven `:input/commit-on` and `:input/validate-on` policies.
- Full ARIA linkage (`<label for>`, `:aria-describedby`, `:aria-invalid`,
  `role="alert"` for errors).

## 4. Testing & Sketchbook Policy

- **Pure PBT**: Write `clojure.test.check` + `malli.generator` properties
  for every `.cljc` state machine and skin resolver.
- **Browser Unit Tests**: Test DOM, caret, IME, focus, ARIA, and skins via
  Shadow-cljs `:browser-test` + Playwright headless Chromium.
- **Selective Execution**: Run targeted namespaces/vars during iteration;
  run the full suite before finishing a wave.
- **Storybook Requirement**: Every extracted component MUST ship with an
  ESM export in `dev/cljs_components/storybook/` and a CSF3 story under
  `stories/` showing key states across `:unstyled`, `:semantic-css`, and
  `:tailwind-md3`.

## 5. Git & Reference Hygiene

- Keep commits small, atomic, and scoped to one wave or component.
- Preserve `docs/clojure.md` untouched.
- Keep `skills/cljs-components/SKILL.md` in sync when public APIs change.
- Do NOT push to remote unless explicitly requested.
