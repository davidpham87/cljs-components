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

## 2. Storybook Explorer (`@storybook/react-vite`)

Storybook is the industry-standard explorer for React components. We wire
Reagent 2 components into Storybook 11 through a minimal `shadow-cljs`
`:target :esm` build (`target/storybook-cljs/stories.js`), keeping `dev/`
and `stories/` out of library `:paths` so consumers pay zero bundle cost.

### 2.1 Bridge Architecture

- `dev/cljs_components/storybook/bridge.cljs`:
  `reagent->react` wraps Reagent fns via `r/reactify-component` and
  converts string props (`skin`, `theme`) to keywords. Exports
  `apply-theme!` for Storybook's global toolbar decorator.
- `dev/cljs_components/storybook/wave0.cljs`:
  Exports `ThemeShowcase` and `SkinShowcase` comparing `:tailwind-md3`,
  `:semantic-css`, and `:unstyled` side by side.
- `.storybook/main.js` & `.storybook/preview.jsx`:
  Imports `public/css/app.css` and exposes toolbar switchers for `skin`
  and `theme` (defaulting to `:system`).
- `stories/*.stories.jsx`:
  Standard CSF3 stories with `argTypes` controls.

### 2.2 Commands

- `npm run storybook`: compiles CSS + CLJS ESM, starts Storybook on `:6006`.
- `npm run storybook:build`: writes static site to `target/storybook-static`.
- `node scripts/verify-storybook.mjs`: Playwright smoke test asserting zero
  console/page errors and rendered `[data-slot="root"]` nodes.

## 3. Library Packaging & Reuse Contract

### 3.1 `deps.edn` Layout (Completed in Wave 0)

Unused backend template deps (`http-kit`, `org.babashka/json`,
`djblue/portal`, `honeysql`, `camel-snake-kebab`) were removed from root
`:deps`.

```clojure
{:paths ["src" "resources"]

 :deps {metosin/malli {:mvn/version "0.20.3"}}

 :aliases
 {:cljs
  {:extra-deps {reagent/reagent   {:mvn/version "2.0.1"}
                re-frame/re-frame {:mvn/version "1.4.7"}}}
  :dev
  {:extra-paths ["dev"]}
  :storybook
  {:extra-paths ["dev"]}
  :test
  {:extra-paths ["test"]
   :extra-deps  {org.clojure/test.check {:mvn/version "1.1.1"}
                 day8.re-frame/test     {:mvn/version "0.1.5"
                                         :exclusions [org.clojure/clojurescript
                                                      reagent/reagent
                                                      re-frame/re-frame]}
                 io.github.cognitect-labs/test-runner
                 {:git/tag "v0.5.1" :git/sha "dfb30dd"}}
   :exec-fn     cognitect.test-runner.api/test}
  :shadow-cljs
  {:extra-deps {thheller/shadow-cljs {:mvn/version "3.6.0"}}}
  :nrepl
  {:extra-deps {nrepl/nrepl       {:mvn/version "1.8.0"}
                cider/cider-nrepl {:mvn/version "0.64.1"}}
   :main-opts  ["-m" "nrepl.cmdline"
                "--middleware"
                "[cider.nrepl/cider-middleware]"]}}}
```

*Why keep `reagent` / `re-frame` in `:cljs`?* Consumers control their
exact React/Reagent/Re-frame versions while pure `.cljc` headless
namespaces remain usable from JVM Clojure (and Babashka with
`metosin/malli` supplied via `-Sdeps` or `~/.babashka/bb.edn`) without
JS deps.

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

### 3.3 CI Workflow (`.github/workflows/ci.yml`)

CI runs:
1. Semantic CSS class parity (`bb scripts/check-css-parity.clj`).
2. JVM `.cljc` unit + PBT tests (`clojure -X:test`).
3. Tailwind CSS build (`npm run css:build`).
4. Shadow-cljs `:browser-test` + headless Playwright Chromium runner.
5. Shadow-cljs `:storybook` + `storybook build` + smoke verifier.
