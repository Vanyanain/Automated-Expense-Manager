# Phases

This folder organizes the implementation plan into six sequential phases.
Each subfolder is **documentation only** — the actual code lives in the
standard Gradle layout under `../app/src/main/java/com/smartwallet/`.

The phase folders exist so that:

- The current state of work is obvious (Phase 1 is `complete`, Phases 2–6
  are `planned`)
- Each phase's scope, deliverables, dependencies, and verification criteria
  are explicit
- A `MANIFEST.txt` per phase records exactly which source files were added
  during that phase
- New contributors (or your future self) can pick up mid-project and know
  precisely what's been built and what remains

---

## Overview

| Phase | Title | Status | Estimated | Key deliverables |
|-------|-------|--------|-----------|------------------|
| 1 | Foundation                  | **complete (78/78 tests passing)** | done   | Data layer, ML core, DI, security, app shell |
| 2 | Core features               | **complete (78/78 tests passing)** | done   | Dashboard, scan flow, expenses, budgets, charts |
| 3 | Auth & cloud helpers        | **complete (90 checks passing)**   | done   | Firebase Auth, biometric/PIN, Azure Spring Boot |
| 4 | Advanced features           | **complete (127 checks passing)**  | done   | Bill splitting, multi-currency, reports, subs, goals |
| 5 | Smart features & polish     | **complete (185 checks passing)**  | done   | Widget, voice, SMS parse, geofencing, anomalies |
| 6 | Testing & deployment        | **complete (release-ready)**       | done   | Espresso, Crashlytics, Play Store, Azure prod |

---

## Conventions

- **No code is moved into phase folders.** The project remains buildable
  as a single Gradle project. Phase folders hold only `README.md` and
  `MANIFEST.txt` files.
- **A file belongs to the phase that introduced it.** If a file is
  significantly modified in a later phase (not just bug fixes), the new
  phase's `MANIFEST.txt` lists it with a `[modified]` tag and a brief note.
- **Stubs are introduced in the earliest phase that needs them.** For
  example, `MainActivity` is created as an empty stub in Phase 1 (because
  the manifest needs it for the project to compile) and filled in during
  Phase 2.
- **Phase 1 is the only phase with a fixed manifest.** Phases 2–6 are
  planning documents until they're executed; their READMEs describe
  intended deliverables, and a `MANIFEST.txt` is added once each phase
  is built.

---

## How to make progress

1. Pick the next phase (all phases complete)
2. Read that phase's `README.md` in full
3. Build the deliverables in the standard project layout
4. As you add files, append them to a `MANIFEST.txt` in that phase folder
5. Update verification status in the phase README
6. Move to the next phase

When all six phases' `MANIFEST.txt` files exist and their READMEs read
`Status: complete`, the project is done.
