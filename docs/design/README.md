# cljs-components Design Documentation

This directory holds the Phase 1 Hammock design, constraints, cross-project
component audit, and packaging specification for `cljs-components`.

The library extracts reusable Reagent + Re-frame UI primitives from the four
sibling ClojureScript repositories while strictly separating pure behavior,
state management, and visual styling.

## Document Index

| Doc | Scope |
| :--- | :--- |
| [00-hammock](00-hammock-and-constraints.md) | Problem, facts, constraints |
| [01-arch](01-architecture-behavior-style.md) | 4-layer design & open skins |
| [02-input](02-text-input-design.md) | Text input family & wireframes |
| [03-inv](03-component-inventory-and-roadmap.md) | Audit, non-goals & roadmap |
| [04-test](04-testing-sketchbook-and-packaging.md) | Tests, Sketchbook & deps |

## Related References

- [../clojure.md](../clojure.md): Rich Hickey philosophy and LLM personas.
- [../../AGENTS.md](../../AGENTS.md): Repository rules for coding agents.
- [SKILL.md](../../skills/cljs-components/SKILL.md): Reusable Antigravity
  skill for consuming and extending the library.

## Delivery Phases

| Phase | Deliverable | Status |
| :--- | :--- | :--- |
| Phase 1 | Design, constraints, audit, `AGENTS.md`, skill | Complete |
| Wave 0 | `deps.edn`, theme, skins, tests, Storybook | Complete |
| Wave 1 | Text input family (`text-input`, `field`, `code`) | Complete |
| Wave 2 | Core form, action, and display primitives | Complete |
| Wave 3 | Layout, tabs, navigation, and modal dialog primitives | Complete |
| Wave 4 | Data-driven controls, inspector, and fullscreen overlay | Complete |
| Gate 0 | Standalone `:tailwind-md3`, `roving`, `util.dom`, gems | Complete |
| Wave 5 | P0 forms, pagination, upload, overlays, `combobox` | Complete |
| Wave 6 | P1 inputs, `command`, `date-picker`, `tree`, `sheet` | Complete |
| Wave 7 | P2 data, content, UX, resizable `split-view` | Complete |
| Icons & Nav | `ui.icons` (33), recursive drawer tree nav (74) | Complete |
| Easy API | `headless.choices`, `rf.state`, `easy` (24) | Complete |

## Core Principle

Behavior is immutable data and pure `.cljc` state transitions. Styling is
open, swappable data maps. Host apps compose both without inheriting domain
coupling or fighting framework lock-in.
