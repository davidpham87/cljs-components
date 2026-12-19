# 03: Component Inventory & Extraction Roadmap

This document catalogs reusable UI primitives audited across all four
sibling repositories, defines explicit non-goals, and orders extraction
into verifiable waves.

## 1. Cross-Project Component Audit

Abbreviations for source repos:
- `ECV` = `easy-cv`
- `BWD` = `bb-web-ds-tools`
- `3JS` = `cljs-threejs-discovery`
- `RGF` = `regal-fitter`

| Component | Sources | Target Namespace | Headless | RF Slice | Wave |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Theme tokens & FX | `ECV`, `BWD` | `theme` | Pure map | Optional | W0 |
| Skin registry | `ECV` (`styles`) | `style.*` | `.cljc` | No | W0 |
| Text input | `ECV`, `BWD` | `*.text-input` | `.cljc` | Optional | W1 |
| Text field | `ECV`, `BWD` | `*.text-input` | `.cljc` | Optional | W1 |
| Textarea | `ECV`, `BWD` | `*.text-input` | `.cljc` | Optional | W1 |
| Code input | `ECV`, `BWD` | `*.code-input` | `.cljc` | Optional | W1 |
| Button / Info | `ECV`, `BWD` | `ui.button` | Attrs | No | W2 |
| Badge / Chip | `ECV` | `ui.badge` | No | No | W2 |
| Help link button | `ECV`, `BWD` | `ui.button` | Attrs | No | W2 |
| Label | `ECV`, `BWD` | `ui.form` | Attrs | No | W2 |
| Select | `ECV`, `BWD` | `*.select` | `.cljc` | Optional | W2 |
| Alert / Callout | `RGF` | `ui.alert` | Attrs | No | W2 |
| Progress bar | `RGF` | `ui.progress` | ARIA | No | W2 |
| Card/Collapse | `ECV`, `BWD`, `RGF` | `*.card` | `.cljc` | Optional | W2 |
| Table primitives | `ECV`, `BWD`, `RGF` | `*.table` | Sort fn | Optional | W2 |
| Key-value list | `RGF` | `ui.data-display` | No | No | W2 |
| Code pre block | `ECV`, `BWD`, `3JS` | `ui.code-view` | Token fn | No | W2 |
| Headers (page/sec) | `ECV`, `BWD` | `ui.layout` | No | No | W3 |
| Layout primitives | `ECV`, `BWD` | `ui.layout` | No | No | W3 |
| Split view | `ECV`, `BWD` | `*.split-view` | `.cljc` | Optional | W3 |
| Tool view | `BWD` | `ui.layout` | No | No | W3 |
| Tabs / Nav tabs | `ECV`, `BWD`, `RGF` | `*.tabs` | `.cljc` | Optional | W3 |
| Sidebar nav list | `3JS`, `BWD` | `*.sidebar` | `.cljc` | Optional | W3 |
| Top bar & drawer | `ECV`, `BWD` | `*.navigation` | `.cljc` | Optional | W3 |
| Modal `<dialog>` | `ECV`, `BWD` | `*.dialog` | `.cljc` | Optional | W3 |
| Controls panel | `3JS` | `*.controls` | `.cljc` | Optional | W4 |
| EDN inspector | `3JS` | `ui.inspector` | Bound fn | No | W4 |
| Fullscreen overlay | `3JS` | `*.overlay` | `.cljc` | Optional | W4 |
| Async buffer util | `BWD` | `util.async-buffer` | `.cljc` | No | W4 |

## 2. Explicit Non-Goals (Stay in Host Apps)

The following modules contain domain logic, heavy third-party bundles, or
app-specific routing and MUST remain in their host repositories:

- **`easy-cv`**: `cv_blocks.cljs`, `archive_graph.cljs`, CV design presets
  (`styles.cljc` CV-specific keys), SQLite/DataScript/LaTeX/PDF/AI views.
- **`bb-web-ds-tools`**: `workspace_shell.cljs` VFS persistence,
  `landing/animations/*`, Monaco editor npm bundle, wiki URLs, app-db view.
- **`cljs-threejs-discovery`**: Three.js / R3F scenes, Pólya lesson guides,
  exercise solutions, cosmology/statistics rendering logic.
- **`regal-fitter`**: Clinical trial simulation/enrollment code and Monaco
  wrapper (`editor.cljs`).
- **Router coupling**: `navigation`, `sidebar`, and `top-bar` accept plain
  `{:item/id :item/label :item/href :item/icon}` maps and `:on-select`
  callbacks. They MUST NOT import `reitit`.
- **Heavy editor engines**: Core `cljs-components` ships only the pure
  overlay `code-input`. Monaco or CodeMirror integrations belong in host
  apps or optional adapter repos via `defmethod`.

## 3. Phased Extraction Waves & Exit Gates

### Wave 0: Foundation, Browser Tests & Sketchbook Shell
- Clean root `deps.edn` (move unused backend template deps out of `:deps`).
- Add `theme.cljs`, `resources/css/tokens.css`, `style/core.cljc`, and the
  3 built-in skins (`:unstyled`, `:semantic-css`, `:tailwind-md3`).
- Wire Shadow-cljs `:browser-test` + Playwright headless Chromium runner.
- Wire self-hosted `:sketchbook` shell (`dev/cljs_components/sketchbook/*`).
- *Exit gate*: Theme tests pass in JVM & browser; Sketchbook compiles and
  renders in headless Chromium with zero console errors.

### Wave 1: Flagship Text Input Family
- Implement `headless.text-input`, `rf.text-input`, `ui.text-input`
  (`text-input`, `text-field`, `textarea`), and `ui.code-input`.
- Add full `.cljc` PBT suite and Playwright browser unit tests covering
  caret retention, IME composition, commit policies, clear focus, and skins.
- Add interactive Sketchbook entries for all variants and states.
- *Exit gate*: All PBT + browser tests pass; AST limits pass; Sketchbook
  shows all 3 skins cleanly.

### Wave 2: Core Form, Action & Display Primitives
- Extract `button`, `button-info`, `help-button`, `badge`, `label`,
  `select`, `alert`, `progress-bar`, `card`, `collapsible-card`, `table`
  (with pure `sortable-header` state helper), `key-value-list`, and
  `code-view`.
- *Exit gate*: Selective PBT + browser tests + Sketchbook entries per item.

### Wave 3: Layout, Tabs, Navigation & Dialog Primitives
- Extract `page-container`, `container`, `section`, `grid`, `flex-row`,
  `flex-col`, `page-header`, `section-header`, `split-view` (replacing
  `easy-cv`'s global `split-state` atom with isolated controlled/RF state),
  `tool-view`, `tabs`, `nav-tabs`, `sidebar`, `top-bar`, `nav-drawer`
  (native `<dialog>`), and `modal-dialog`.
- *Exit gate*: Keyboard APG tests (`ArrowLeft`/`Right`/`Home`/`End`/`Escape`)
  pass in Chromium; no global mutable atoms remain.

### Wave 4: Data-Driven Controls & Utilities
- Extract `controls-panel` (`:range`, `:toggle`, `:choice`, plus `:text`
  reusing Wave 1!), bounded `edn-inspector`, `fullscreen-overlay`, and
  `async-buffer` (optional helper).
- Sketchbook upgrades itself to dogfood the extracted `controls-panel`,
  `sidebar`, `tabs`, and `edn-inspector`.
- *Exit gate*: Full CI green; ready to adopt in `easy-cv` and next projects.
