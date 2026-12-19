# 01: Architecture — Behavior, State & Style

`cljs-components` separates every UI primitive into four strictly layered
concerns with unidirectional dependencies. Lower layers never import higher
layers.

## 1. Four-Layer Architecture

```
+----------------------------------------------------------------------------+
| Layer 4: Thin Reagent Adapters  (src/cljs_components/ui/*.cljs)            |
|   Wires headless attrs + resolved skin slots + DOM/React lifecycle hooks.  |
|   Zero business rules, zero hardcoded themes, zero global mutable atoms.   |
+---------------------+-------------------------------+----------------------+
                      |                               |
                      v                               v
+----------------------------------+  +--------------------------------------+
| Layer 2: Isolated Re-frame Slice |  | Layer 3: Style-as-Data & Open Skins  |
|   (src/cljs_components/rf/*.cljs)|  |   (src/cljs_components/style/*.cljc) |
|   Opt-in, keyed by :rf/id under  |  |   (src/cljs_components/theme.cljs)   |
|   [:cljs-components/state id].   |  |   Multimethod resolve-skin -> maps   |
|   Pure handlers + explicit reg-fx|  |   of {:slot "static classes"}.       |
+---------------------+------------+  +-------------------+------------------+
                      |                                   |
                      v                                   v
+----------------------------------------------------------------------------+
| Layer 1: Pure Headless Behavior  (src/cljs_components/headless/*.cljc)     |
|   Pure state machines, Malli open-map schemas, ARIA/DOM attr builders,     |
|   keyboard intent dispatchers. ZERO DOM, Reagent, Re-frame, or CSS deps.   |
+----------------------------------------------------------------------------+
```

### Layer 1: Pure Headless Behavior (`headless/*.cljc`)

- Runs identically on JVM Clojure (for fast `test.check` PBT) and
  ClojureScript (in browser tests and production bundles).
- Owns state maps, pure transition functions (`(fn [state event] state')`),
  keyboard intent resolution, and WAI-ARIA attribute builders.
- Returns plain data describing *what* a component is and *how* it behaves,
  never *how it looks* and never *how it mutates the DOM*.

### Layer 2: Isolated Re-frame State & Effects (`rf/*.cljs`)

- Completely **opt-in**. Every component works in:
  - **Controlled Mode**: Host passes `:value` and `:on-change` (or plain
    callbacks). No Re-frame registration required to render.
  - **Re-frame Mode**: Host passes `:rf/id` (isolated library state under
    `[:cljs-components/state instance-id]`) or explicit `:rf/sub` /
    `:rf/event` vectors bound to the host's own `app-db` slice.
- Multiple instances of the same component never collide because every
  keyed path includes `instance-id`.
- Side effects (debounce timers, focus requests, CSS custom property writes,
  `localStorage` theme persistence) live strictly in `rf/reg-fx` handlers.

### Layer 3: Style-as-Data & Open Skins (`style/*.cljc`, `theme.cljs`)

Styling is resolved via an open multimethod returning a **slot class map**
for the component's current state:

```clojure
(defmulti resolve-skin
  "Returns a map of {slot-kw class-string} for a component and state."
  (fn [skin-id component-id _state]
    [skin-id component-id]))

(defmethod resolve-skin :default
  [_ _ _]
  {})
```

Built-in skins ship as separate namespaces so consumers only pay for what
they require:

| Skin ID | Output | Best Fit |
| :--- | :--- | :--- |
| `:unstyled` | Empty classes + `data-slot`/`data-state` | Custom CSS |
| `:semantic-css` | `.cc-*` classes + `--cc-*` CSS vars | Plain CSS apps |
| `:tailwind-md3` | Static Tailwind v4 + MD3 vars | Tailwind v4 apps |

**Slot Override Accretion**: Callers may customize any slot without forking
the component via `:skin` (keyword), `:slots` (`{:input "extra-cls"}`),
`:slot-mode` (`:merge` default or `:replace`), and `:class` (root slot).

**Tailwind v4 Oxide Scanner Invariant**: Every Tailwind utility class in
`style.tailwind-md3` MUST be a complete static string literal. Dynamic
concatenation such as `(str "bg-" color)` is forbidden because Oxide scans
`.cljs`/`.cljc` files as plain text.

**Theme Engine (`theme.cljs`)**: Extracted from `easy-cv/ui/theme.cljs` and
generalized to emit `--cc-*` CSS custom properties (with optional MD3 and
Portal alias output for seamless migration of `easy-cv` and
`bb-web-ds-tools`). Supports all 12 built-in Portal palettes plus `:system`
with `prefers-color-scheme` and `storage` event listeners.

### Layer 4: Thin Reagent Adapters (`ui/*.cljs`)

- Minimal Hiccup rendering that joins:
  1. Pure attributes from `headless.*` (`build-attrs`).
  2. Slot class strings from `style/resolve-slots`.
  3. Event callbacks routed to either Controlled callbacks or `rf/dispatch`.
- Browser-only lifecycle logic is isolated to tiny helper functions (e.g.,
  `<dialog>.showModal()`, textarea caret sync, IME handlers).
- Every rendered element exposes stable `data-slot="<slot>"` and
  `data-state="<state>"` attributes so CSS skins and browser tests target
  semantics rather than fragile utility classes.

## 2. Unidirectional Dataflow & State Isolation

```
User / DOM Event (change, keydown, composition, blur, click)
        |
        v
[UI Adapter] --raw event--> [Behavior Mode Router]
                                 |             |
              Controlled Mode    |             |  Re-frame Mode
                                 v             v
                 (local r/atom draft)    (rf/dispatch [:cc/.. id])
                   + host callback             |
                                 |             v
                                 |   [Pure Event Handler -> :db + :fx]
                                 |      calls headless/*.cljc fn
                                 v             |
                 [Next Immutable State Snapshot]
                                 |
          +----------------------+----------------------+
          v                                             v
[headless/build-attrs]                       [style/resolve-slots]
          |                                             |
          +----------------------+----------------------+
                                 v
                      [Hiccup Vector -> DOM]
```

## 3. Simplicity Score Target Checklist

Design-level Rich Hickey Simplicity Score audit (target `>= 90/100`, hard
gate `>= 80/100`):

| Dimension | Score | Evidence |
| :--- | :--- | :--- |
| State / Time | 19/20 | Pure `.cljc` fns; epochal slices; no globals |
| Data / Behavior | 19/20 | Open maps, slots, Malli, `defmulti` skins |
| I/O vs Logic | 18/20 | Timers, focus, DOM, storage in `rf/reg-fx` |
| Mech. vs Policy | 19/20 | Commit/validate timing & skins are policy |
| Decoupling | 18/20 | 4 acyclic layers; no domain/router coupling |
| **Total** | **93/100** | Exceeds `>= 80/100` gate |

Note on the small deduction (-7): native browser APIs (`<dialog>`, IME
events, and caret restoration) still require minimal imperative interop at
Layer 4. Keeping those shims isolated prevents the complexity from leaking
into Layers 1-3.
