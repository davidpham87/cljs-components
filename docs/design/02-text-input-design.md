# 02: Text Input Family Design (Flagship)

Text input is the highest-leverage, most bug-prone primitive in Reagent and
Re-frame apps. Solving it cleanly first validates all four architectural
layers, the browser unit test harness, and the Sketchbook explorer.

## 1. Six Classic Pitfalls Solved

1. **Async `rf/dispatch` caret jump**:
   When a controlled `<input>` dispatches asynchronously on every keystroke,
   React reconciles an older value and moves the caret to the end of the
   string during mid-string edits.
   *Solution*: A synchronous draft buffer holds the immediate DOM string
   during editing; external prop updates pass through a pure
   `reconcile-external` function (generalized from
   `bb-web-ds-tools/editor/reconcile-prop-update`) that never clobbers an
   active local edit unless the external source genuinely changed.
2. **IME composition corruption**:
   CJK input methods and dead-key accents emit `change` events mid-syllable.
   *Solution*: `composing?` tracks `compositionstart` / `compositionend`.
   Parsing, validation, and commit are gated while `composing?` is `true`,
   then flushed once when composition ends.
3. **Raw draft vs. coerced domain value**:
   Editing a number (`"-"`, `"3."`, `"1e"`) or EDN map (`"{:a"`) breaks if
   the input immediately renders `(str (parse raw))`.
   *Solution*: Separate `:input/draft` (exact DOM string) from `:input/value`
   (parsed domain value) and `:input/committed-value` (last emitted value).
4. **Commit & validation timing policies**:
   Hardcoding "validate and save on every keystroke" creates noisy errors
   and thrashing workers.
   *Solution*: Data-driven `:input/commit-on` (`#{:change :blur :enter}` +
   optional `:input/debounce-ms`) and `:input/validate-on` (`:change`,
   `:blur`, `:submit`, or `:touched`).
5. **Incomplete ARIA field wiring**:
   Missing `<label for>` or unlinked error text breaks screen readers.
   *Solution*: Deterministic ID generation links `<label :for>`,
   `<input :id>`, helper text, and live error region via `:aria-describedby`,
   `:aria-invalid`, `:aria-required`, and `role="alert"`.
6. **Complected styling**:
   *Solution*: `headless.text-input` and `rf.text-input` contain zero CSS or
   Tailwind strings. Skins style semantic slots exclusively.

## 2. Pure `.cljc` State Machine

### 2.1 Open-Map State Shape

```clojure
{:input/id              "email-field"
 :input/draft           "ada@lovelace.org"  ;; exact string shown in DOM
 :input/value           "ada@lovelace.org"  ;; parsed domain value
 :input/committed-value "ada@lovelace.org"  ;; last committed value
 :input/last-external   "ada@lovelace.org"  ;; for prop reconciliation
 :input/focused?        false
 :input/composing?      false
 :input/touched?        false
 :input/dirty?          false
 :input/password-shown? false
 :input/parse-error     nil
 :input/errors          []                  ;; [{:error/code :error/message}]
 :input/valid?          true
 :input/disabled?       false
 :input/read-only?      false}
```

### 2.2 Pure Transition Functions (`cljs-components.headless.text-input`)

| Function | Signature / Role |
| :--- | :--- |
| `init-state` | `[props] -> state` (builds initial draft via `:input/format`) |
| `on-change` | `[state raw-text props] -> {:state s :effects [...]}` |
| `on-composition-start` | `[state] -> state` (`:input/composing? true`) |
| `on-composition-end` | `[state raw-text props] -> {:state s :effects [...]}` |
| `on-focus` | `[state] -> state` |
| `on-blur` | `[state props] -> {:state s :effects [...]}` |
| `on-key-down` | `[state key-event-map props] -> {:state s :effects [...]}` |
| `commit` | `[state props] -> {:state s :effects [...]}` |
| `clear` | `[state props] -> {:state s :effects [...]}` (requests refocus) |
| `reset` | `[state value props] -> state` |
| `reconcile-external` | `[state ext-val props] -> state` (cursor-safe sync) |
| `build-input-attrs` | `[state props] -> attrs` (ARIA, `type`, `value`) |
| `build-slot-state` | `[state] -> data-attrs` (`data-state`, etc.) |

Effect intents returned as plain data (never executed in `.cljc`):
`[:fx/emit-commit val]`, `[:fx/schedule-debounce ms val]`,
`[:fx/cancel-debounce]`, `[:fx/focus-input id]`.

### 2.3 Malli Schemas (Open Maps)

```clojure
(def ValidationError
  [:map
   [:error/code :keyword]
   [:error/message :string]])

(def TextInputProps
  [:map {:closed false}
   [:input/id {:optional true} :string]
   [:input/type {:optional true}
    [:enum :text :search :email :url :password :number :textarea :code]]
   [:input/commit-on {:optional true}
    [:set [:enum :change :blur :enter :mod-enter]]]
   [:input/validate-on {:optional true}
    [:enum :change :blur :submit :touched]]
   [:input/debounce-ms {:optional true} [:int {:min 0}]]
   [:input/max-length {:optional true} [:int {:min 1}]]
   [:input/parse {:optional true} fn?]
   [:input/format {:optional true} fn?]
   [:input/validate {:optional true} fn?]
   [:skin {:optional true} :keyword]
   [:slots {:optional true} [:map-of :keyword :string]]])
```

## 3. Unified Family (One Engine, Four Views)

| Component | Purpose |
| :--- | :--- |
| `text-input` | Bare accessible `<input>` (`:text`, `:search`, etc.) |
| `text-field` | Label, required marker, prefix/suffix, clear, helper, error |
| `textarea` | Multiline input with optional auto-grow and `Mod+Enter` commit |
| `code-input` | Overlay `<textarea>` + `<pre>`, gutter, diagnostics |

`code-input` generalizes `easy-cv`'s `code_colors.cljs` + `editor.cljs`.
Tokenizing is an injected pure function returning
`[{:tok/type :keyword :tok/text "..."}]`. Heavy engines (Monaco,
CodeMirror) remain external opt-in `defmethod` extensions in host apps.

## 4. ASCII Wireframes (<= 80 Chars Wide)

### 4.1 `text-field` Slot Anatomy

```
  :root
+----------------------------------------------------------------------------+
| :label                                                                     |
|   Email address *                                                          |
| :control                                                                   |
| +------------------------------------------------------------------------+ |
| | :prefix | :input                                 | :clear-btn | :suffix| |
| |   [@]   | ada@lovelace.org                       |     [x]    |  [.org]| |
| +------------------------------------------------------------------------+ |
| :helper / :error                                                :counter   |
|   Used for local profile export.                                   16/120  |
+----------------------------------------------------------------------------+
```

### 4.2 State Matrix

```
+---------------+------------------------------------------------------------+
| State         | Visual & ARIA Signal                                       |
+---------------+------------------------------------------------------------+
| Idle          | [ alice@example.com              ]  data-state="idle"      |
| Focused       | [|alice@example.com              ]  data-state="focused"   |
| Composing IME | [ nihon_go___                    ]  data-composing="true"  |
| Error         | [ bad-email                      ]  aria-invalid="true"    |
|               | ! Enter a valid email address.      role="alert"           |
| Disabled      | [ read-only@example.com          ]  disabled + muted slot  |
+---------------+------------------------------------------------------------+
```

### 4.3 `code-input` Layout

```
+----------------------------------------------------------------------------+
| :toolbar   Format: [EDN v]                     [Compact/Expand]  [Apply]   |
+------+---------------------------------------------------------------------+
| 1    | :gutter | :highlight-layer (<pre>, aria-hidden="true")              |
| 2    |         | :input (transparent <textarea>, synced scroll & wrap)     |
| 3    |  {:user/name "Ada"}                                                 |
+------+---------------------------------------------------------------------+
| :diagnostics   [OK: Valid]   or   [L2 Unexpected closing brace]            |
+----------------------------------------------------------------------------+
```

## 5. Verification Matrix

### 5.1 Pure `.cljc` Property-Based Tests (`clojure.test.check`)

- **Reconciliation idempotence**: applying `reconcile-external` twice with
  the same value produces the exact same state map.
- **Draft preservation**: mid-edit unparseable drafts (e.g., `"-"` for
  `:number`) stay intact in `:input/draft` without mutating `:input/value`.
- **IME gating invariant**: while `:input/composing?` is `true`, `on-change`
  never emits `:fx/emit-commit` and never updates `:input/errors`.
- **Dirty flag equivalence**: `:input/dirty?` equals
  `(not= (:input/value s) (:input/committed-value s))` after non-composing
  transitions.
- **ARIA completeness**: whenever helper or error text is present,
  `:aria-describedby` includes every rendered message element ID.

### 5.2 Real Browser Unit Tests (`:browser-test` + Playwright)

- Mid-string character insertion preserves `selectionStart` and
  `selectionEnd` under Re-frame mode.
- Dispatching `compositionstart`, `input`, and `compositionend` suppresses
  premature validation/commit and flushes exactly once on end.
- `:commit-on #{:blur}`, `#{:enter}`, and `:debounce-ms` fire as declared.
- Clicking `:clear-btn` empties draft, emits commit, and restores focus.
- Invalid field sets `aria-invalid="true"` and renders `role="alert"` text.
- Switching `:unstyled`, `:semantic-css`, and `:tailwind-md3` preserves
  identical DOM structure, ARIA attributes, and state transitions.
