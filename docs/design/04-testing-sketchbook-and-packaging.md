# 04: Browser Testing, Sketchbook & Packaging

This document specifies how `cljs-components` verifies behavior in a real
browser, lets humans inspect every component interactively via Sketchbook,
and ships cleanly to downstream ClojureScript projects.

## 1. Dual Test Pyramid

1. **JVM / Node Pure PBT (`clojure.test.check` + `malli.generator`)**:
   Tests Layer 1 (`.cljc` headless state machines, reconciliation, ARIA
   builders, sort/filter helpers) and Layer 3 (skin slot map completeness,
   theme variable derivation).
2. **Real Browser Unit Tests (`shadow-cljs :browser-test` + Playwright)**:
   Tests Layer 2 + Layer 4 in headless Chromium against real React 19,
   Reagent 2.0, Re-frame 1.4, DOM events, caret positions, IME composition,
   native `<dialog>`, and CSS custom properties.

### 1.1 Browser Test Runner Architecture

- Shadow-cljs build `:browser-test`:
  - `:target :browser-test`
  - `:test-dir "target/browser-test"`
  - `:ns-regexp "^cljs-components\\..*-test$"`
  - Dedicated HTML harness with an empty `#test-mount` node cleaned up
    between `deftest` fixtures.
- Headless runner (`scripts/run-browser-tests.mjs` or CLJS Node runner
  mirroring `easy-cv/test/e2e/support.cljs`):
  1. Starts an ephemeral `127.0.0.1:0` HTTP server serving the test build.
  2. Launches headless Chromium via Playwright (reusing cached binaries).
  3. Navigates to the test page, optionally passing `?ns=<regex>` for
     selective execution during rapid iteration.
  4. Fails on any `console.error`, `pageerror`, or `cljs.test` fail/error.
  5. Prints concise test counts and exits `0` / `1`.
- Developers can also open the `:browser-test` dev HTTP port directly in a
  browser for interactive debugging and live hot-reload.

## 2. Self-Hosted Sketchbook Explorer

Sketchbook lives under `dev/cljs_components/sketchbook/` and compiles via a
dedicated `:sketchbook` shadow-cljs build. Because `dev/` is NOT in root
`:paths`, consuming apps pay zero bundle cost.

### 2.1 Sketch Spec as Pure Data

Every component registers one or more sketches as plain EDN maps:

```clojure
{:sketch/id            :text-input/email-validation
 :sketch/category      "Inputs"
 :sketch/title         "Email Field (Blur Validation)"
 :sketch/doc           "Draft-safe input with ARIA error announcements."
 :sketch/component     text-field-demo
 :sketch/initial-state {:input/id "demo-email"
                        :input/value ""
                        :input/commit-on #{:blur :enter}
                        :input/validate-on :blur}
 :sketch/controls      [{:control/key :input/disabled?
                         :control/type :toggle
                         :control/label "Disabled"}
                        {:control/key :input/placeholder
                         :control/type :text
                         :control/label "Placeholder"}]
 :sketch/variants      [:idle :focused :error :disabled]}
```

Because sketches are pure data maps, exporting or adapting them to
`no.cjohansen/portfolio` later requires only a thin adapter.

### 2.2 Sketchbook UI Wireframe (<= 80 Chars Wide)

```
+----------------------------------------------------------------------------+
| Sketchbook | Skin:[MD3 v] Theme:[Dark v] Viewport:[Desk|Tab|Mob] [Reset]   |
+-------------------+--------------------------------+-----------------------+
| Filter: [_______] | Inputs > Email Field           | Controls & Inspector  |
|-------------------|--------------------------------|-----------------------|
| Inputs            | Live Stage (skin:tailwind-md3) | [Props] [EDN] [ARIA]  |
| > Text Input      | +----------------------------+ |-----------------------|
| * Text Field      | | Email address *            | | [x] Disabled          |
|   Textarea        | | [@|ada@lovelace.org  |x]   | | Placeholder:          |
|   Code Input      | | Used for local export.     | | [you@example.com___]  |
| Actions           | +----------------------------+ |-----------------------|
|   Button          | Variants:                      | {:input/draft "ada.." |
|   Badge           |  [Idle] [Error] [Disabled]     |  :input/valid? true   |
| Layout & Nav      |                                |  :input/dirty? false} |
|   Tabs / Sidebar  |                                |                       |
+-------------------+--------------------------------+-----------------------+
```

### 2.3 Sketchbook Capabilities

- **Category sidebar + live search**: Instant keyboard-navigable lookup.
- **Skin switcher**: Toggle `:unstyled`, `:semantic-css`, `:tailwind-md3`.
- **Theme switcher**: Toggle all 12 Portal palettes plus `:system`.
- **Viewport presets**: Desktop (`100%`), Tablet (`768px`), Mobile (`375px`).
- **Variant gallery**: Render key states side by side for visual audits.
- **Data-driven prop knobs**: Driven by `controls-panel` (dogfooding W4).
- **Bounded EDN & ARIA inspector**: Shows live state map and emitted attrs.

## 3. Library Packaging & Reuse Contract

### 3.1 Target `deps.edn` Layout (Wave 0 Cleanup)

Move unused backend template deps (`http-kit`, `org.babashka/json`,
`djblue/portal`, `honeysql`, `camel-snake-kebab`) out of root `:deps`.

```clojure
{:paths ["src" "resources"]

 :deps {metosin/malli {:mvn/version "0.20.3"}}

 :aliases
 {:cljs
  {:extra-deps {reagent/reagent   {:mvn/version "2.0.1"}
                re-frame/re-frame {:mvn/version "1.4.7"}}}
  :dev
  {:extra-paths ["dev"]}
  :sketchbook
  {:extra-paths ["dev"]}
  :test
  {:extra-paths ["test"]
   :extra-deps  {org.clojure/test.check {:mvn/version "1.1.1"}
                 io.github.cognitect-labs/test-runner
                 {:git/tag "v0.5.1" :git/sha "dfb30dd"}}
   :exec-fn     cognitect.test-runner.api/test}
  :shadow-cljs
  {:extra-deps {thheller/shadow-cljs {:mvn/version "3.5.14"}}
   :main-opts  ["-m" "shadow.cljs.devtools.cli"]}}}
```

*Why keep `reagent` / `re-frame` in `:cljs` or peer deps?* Consumers control
their exact React/Reagent/Re-frame versions while pure `.cljc` headless
namespaces remain usable from JVM Clojure and Babashka without JS deps.

### 3.2 Consuming `cljs-components` in Future Projects

1. **Add dependency** in host `deps.edn`:
   ```clojure
   io.github.davidpham87/cljs-components
   {:git/url "https://github.com/davidpham87/cljs-components"
    :git/sha "<pinned-sha>"}
   ```
   Or during local co-development: `{:local/root "../cljs-components"}`.
2. **Choose a styling mode**:
   - `:unstyled`: Load no CSS; target `[data-slot]` and `[data-state]`.
   - `:semantic-css`: Include `tokens.css` + `semantic.css`.
   - `:tailwind-md3`: Include `tokens.css` and add Tailwind v4 `@source`
     pointing at the `cljs-components` `src/` path.
3. **Register custom skins** (optional): Add `defmethod resolve-skin`
   for `[:my-app :text-field]` without modifying library code.
4. **Pick Controlled or Re-frame mode** per component instance.

### 3.3 Target CI Workflow (`.github/workflows/ci.yml`)

Future CI waves will run:
1. Code limits check (`check_code_limits.py`) + `cljfmt` / `clj-kondo`.
2. JVM `.cljc` unit + PBT tests (`clojure -X:test`).
3. Shadow-cljs `:browser-test` compile + headless Playwright Chromium run.
4. Shadow-cljs `:sketchbook` release compile check.
