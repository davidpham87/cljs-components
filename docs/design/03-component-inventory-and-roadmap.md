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
| Roving focus util | Core | `headless.roving` | `.cljc` | No | G0 |
| DOM/Fullscreen | `3JS` | `util.dom` | No | No | G0 |
| Extra syntax | `ECV` | `headless.syntax` | `.cljc` | No | G0 |
| Icon/Copy button | `ECV` | `ui.button` | Attrs | No | Gem |
| Spinner/Skeleton | `ECV` | `ui.loading` | Attrs | No | Gem |
| Empty state | `ECV` | `ui.empty-state` | No | No | Gem |
| Divider/Skip link | `ECV` | `ui.layout` | Attrs | No | Gem |
| Disclosure | `ECV` | `ui.disclosure` | No | No | Gem |
| Portal target | `3JS` | `ui.portal` | No | No | Gem |
| Theme switcher | `ECV` | `ui.theme-switcher` | No | Theme | Gem |
| Confirm dialog | `ECV` | `ui.dialog` | `.cljc` | Optional | Gem |
| Checkbox / Group | Core | `*.checkbox` | `.cljc` | Optional | W5 |
| Radio group | Core | `*.radio-group` | `.cljc` | Optional | W5 |
| Switch | Core | `*.switch` | `.cljc` | Optional | W5 |
| Pagination | Core | `*.pagination` | `.cljc` | Optional | W5 |
| File upload | Core | `*.file-upload` | `.cljc` | Event | W5 |
| Popover | Core | `*.popover` | `.cljc` | Optional | W5 |
| Dropdown menu | Core | `*.menu` | `.cljc` | Optional | W5 |
| Tooltip | Core | `*.tooltip` | `.cljc` | No | W5 |
| Toast viewport | Core | `*.toast` | `.cljc` | Optional | W5 |
| Combobox | Core | `*.combobox` | `.cljc` | Optional | W5 |
| Accordion | Core | `*.accordion` | `.cljc` | Optional | W6 |
| Breadcrumb | Core | `*.breadcrumb` | `.cljc` | No | W6 |
| Avatar | Core | `*.avatar` | `.cljc` | No | W6 |
| Slider | Core | `*.slider` | `.cljc` | Optional | W6 |
| Tag input | Core | `*.tag-input` | `.cljc` | Optional | W6 |
| Toggle group | Core | `*.toggle-group` | `.cljc` | Optional | W6 |
| Inline edit | Core | `*.inline-edit` | `.cljc` | Event | W6 |
| Command palette | Core | `*.command` | `.cljc` | Optional | W6 |
| Date picker | Core | `*.date-picker` | `.cljc` | Optional | W6 |
| Tree view | Core | `*.tree` | `.cljc` | Optional | W6 |
| Stepper | Core | `*.stepper` | `.cljc` | Optional | W6 |
| Sheet | Core | `*.sheet` | `.cljc` | Optional | W6 |
| Virtual list | Core | `*.virtual-list` | `.cljc` | No | W7 |
| Diff viewer | Core | `*.diff` / `ui.diff-viewer` | `.cljc` | No | W7 |
| Markdown view | Core | `*.markdown` / `ui.markdown-view` | `.cljc` | No | W7 |
| Stat KPI / Chart | Core | `*.stat-kpi` | `.cljc` | No | W7 |
| Context menu | Core | `*.context-menu` | `.cljc` | Optional | W7 |
| Toolbar | Core | `*.toolbar` | `.cljc` | No | W7 |
| Scroll area | Core | `*.scroll-area` | `.cljc` | No | W7 |
| Form controller | Core | `*.form-controller` | `.cljc` | Optional | W7 |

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

### Wave 0: Foundation, Browser Tests & Sketchbook Shell (Shipped)
- Clean root `deps.edn` (move unused backend template deps out of `:deps`).
- Add `theme.cljs`, `resources/cljs_components/tokens.css`,
  `style/core.cljc`, and 3 skins (`:unstyled`, `:semantic-css`,
  `:tailwind-md3`).
- Wire Shadow-cljs `:browser-test` + Playwright headless Chromium runner.
- Wire self-hosted `:sketchbook` shell (`dev/cljs_components/sketchbook/*`).
- *Exit gate*: Theme tests pass in JVM & browser; Sketchbook compiles and
  renders in headless Chromium with zero console errors.

### Wave 1: Flagship Text Input Family (Shipped)
- Implement `headless.text-input`, `rf.text-input`, `ui.text-input`
  (`text-input`, `text-field`, `textarea`), and `ui.code-input`.
- Add full `.cljc` PBT suite and Playwright browser unit tests covering
  caret retention, IME composition, commit policies, clear focus, and skins.
- Add interactive Sketchbook entries for all variants and states.
- *Exit gate*: All PBT + browser tests pass; AST limits pass; Sketchbook
  shows all 3 skins cleanly.

### Wave 2: Core Form, Action & Display Primitives (Shipped)
- Extract `button`, `button-info`, `help-button`, `badge`, `label`,
  `select`, `alert`, `progress-bar`, `card`, `collapsible-card`, `table`
  (with pure `sortable-header` state helper), `key-value-list`, and
  `code-view`.
- *Exit gate*: Selective PBT + browser tests + Sketchbook entries per item.

### Wave 3: Layout, Tabs, Navigation & Dialog Primitives (Shipped)
- Extract `page-container`, `container`, `section`, `grid`, `flex-row`,
  `flex-col`, `page-header`, `section-header`, `split-view` (replacing
  `easy-cv`'s global `split-state` atom with isolated controlled/RF state),
  `tool-view`, `tabs`, `nav-tabs`, `sidebar`, `top-bar`, `nav-drawer`
  (native `<dialog>`), and `modal-dialog`.
- *Exit gate*: Keyboard APG tests (`ArrowLeft`/`Right`/`Home`/`End`/`Escape`)
  pass in Chromium; no global mutable atoms remain.

### Wave 4: Data-Driven Controls & Utilities (Shipped)
- Extract `controls-panel` (`:range`, `:toggle`, `:choice`, plus `:text`
  reusing Wave 1!), bounded `edn-inspector`, `fullscreen-overlay`, and
  `async-buffer` (optional helper).
- Sketchbook upgrades itself to dogfood the extracted `controls-panel`,
  `sidebar`, `tabs`, and `edn-inspector`.
- *Exit gate*: Full CI green; ready to adopt in `easy-cv` and next projects.

### Gate 0: Stabilization & Extracted Sibling Gems (Shipped)
- Standalone `:tailwind-md3` (zero `.cc-*` class leaks), 4-arg
  `style.core/resolve-slots` with `merge-root-class`, and extended
  `theme/palettes` (`register-palette!`, semantic CSS vars, dynamic
  storage key).
- Text/select/control fixes: IME pending external stash, cancel-debounce
  on parse failure, consistent `rf.text-input/dom-id-for`, `:rf/sub` +
  `:rf/event` support on `text-input`, type-tagged `select/encode-dom-val`,
  `async-buffer/coalesced-count`, `clamp-range-val`, and stable
  `fullscreen-overlay` shell identity.
- Shared `headless.roving` keyboard helper and `util.dom` browser helpers
  (`prefers-reduced-motion?`, Fullscreen API, `set-siblings-inert!`).
- Extracted `easy-cv` & `cljs-threejs-discovery` gems: `icon-button`,
  `copy-button`, `ui.loading` (`spinner`, `skeleton`), `ui.empty-state`,
  `divider`, `skip-link`, `ui.disclosure`, `ui.portal`,
  `ui.theme-switcher`, `confirm-dialog`, and syntax dialects (`:yaml`,
  `:html`, `:markdown`, `:latex`, `:csl-json`, EDN `##Inf`/`##-Inf`/`##NaN`).

### Wave 5: P0 Form & Overlay Primitives (Shipped)
- Forms & navigation: `checkbox` (+ group), `radio-group`, `switch`,
  `pagination`, and `file-upload` (controlled or `:rf/event`).
- Overlays & pickers: `popover`, `menu` (via `roving`), `tooltip`,
  `toast`, and `combobox` (composing `text-input` + `roving`).
- Companion stylesheet `resources/cljs_components/semantic_p0.css`
  alongside `semantic_wave3.css` and `semantic_wave4.css`.
- *Exit gate*: PBT + `clj-kondo` + AST limits pass across all new modules.

### Wave 6: P1 Inputs, Navigation & Rich Widgets (Shipped)
- Inputs & display: `accordion`, `breadcrumb`, `avatar`, `slider`,
  `tag-input`, `toggle-group`, and `inline-edit` (controlled or
  `:rf/event`).
- Rich widgets: `command` (`:command-palette`, via `roving`),
  `date-picker` (pure civil-date math), `tree` (`:tree-view`, via
  `roving`), `stepper`, and `sheet` (reusing `point-outside-rect?`).
- Companion stylesheet `resources/cljs_components/semantic_p1.css`
  alongside `semantic_wave3.css`, `semantic_wave4.css`, and
  `semantic_p0.css` (`64` total skin-registered components).
- *Exit gate*: PBT + `clj-kondo` + AST limits pass across all 35 files.

### Wave 7: P2 Data, Content & UX Primitives (Shipped)
- Data & content: `virtual-list` (passive scroll windowing), `diff`
  (`diff-viewer`, bounded LCS DP with lossless fallback), `markdown`
  (`markdown-view`, pure AST-to-Hiccup + `safe-href`, no raw HTML), and
  `stat-kpi` (`stat-kpi` + `chart-shell` accessible table toggle).
- UX & forms: `context-menu` (reuses `headless.menu`), `toolbar`
  (composes `headless.roving` incl. `:dir :rtl`), `scroll-area`, and
  `form-controller` (Malli `explain`/`humanize`).
- Accretion on `split-view`: optional `:split/resizable?`, `:split/pct`,
  `:split/min-pct`, `:split/max-pct`, `rf.split-view/::set-pct`, and
  pointer/keyboard `handle` slot via `--cc-split-pct`.
- Companion stylesheet `resources/cljs_components/semantic_p2.css`
  alongside `semantic_wave3.css`, `semantic_wave4.css`,
  `semantic_p0.css`, and `semantic_p1.css` (`73` total skin-registered
  components).
- *Exit gate*: PBT + `clj-kondo` + AST limits pass across all 25 files.

### Next Steps (Adoption & Polish)
- Host-app migration guides and incremental adoption in `easy-cv`,
  `cljs-threejs-discovery`, and `bb-web-ds-tools`.
- Optional future primitives: `split-button` and `data-table` row
  virtualization (built on `virtual-list`).
