# Android Architecture Study Project

## What this is
A personal learning project for modern Android architecture.
Goal: understand and re-implement, by myself, the key ideas of
Clean Architecture, modularization, Jetpack Compose and unidirectional
data flow (UDF) in a real app-like structure.

The main goal is to learn to **think in architecture**: how to divide modules,
where each responsibility lives, how data flows in one direction, and how to
keep the system maintainable when features grow. The goal is not to produce
code fast, but to be able to answer:

- Why does this module exist? What are its inputs, outputs, and invariants?
- What is allowed to depend on what? (dependency rules)
- Where would a new feature be added, and what would it touch?

## What I learned / focus
- Layered architecture: UI / Domain (UseCase) / Data (Repository, DataSource)
- Multi-module & feature isolation (api + impl)
- State-driven UI with Compose + ViewModel + Flow
- Offline-first with Room + DataStore + WorkManager

## Reference (ideas only, no code copied)
- android/nowinandroid — https://github.com/android/nowinandroid
- android10/Android-CleanArchitecture — Clean Architecture concepts

We study the **ideas** (offline-first, modularization, UDF, repository pattern)
and re-implement them from scratch with our own code.

## Documentation
| Doc | Content |
| --- | --- |
| [docs/01-reference-analysis.md](docs/01-reference-analysis.md) | Analysis of the reference app: what it is, features, module responsibilities |
| [docs/02-architecture-blueprint.md](docs/02-architecture-blueprint.md) | Our own architecture blueprint: module map, dependency rules, data flow, milestones |
| [docs/03-phase-1-notes.md](docs/03-phase-1-notes.md) | Phase 1 notes: Gradle skeleton, `:core:model`, `:core:common`, how to verify |
| [docs/04-phase-2-notes.md](docs/04-phase-2-notes.md) | Phase 2 notes: Room entities/DAOs, repository port + adapter, use cases, ER model |
| [docs/05-phase-3-notes.md](docs/05-phase-3-notes.md) | Phase 3 & 4 notes: Compose UI, ViewModel + StateFlow UDF, manual DI, navigation |
| [docs/06-phase-5-notes.md](docs/06-phase-5-notes.md) | Phase 5 notes: audit findings, search feature, `:core:testing`, CI, architecture guard |

## Roadmap
1. **Phase 0 - Blueprint** (done): architecture docs, module contracts, dependency rules
2. **Phase 1 - Skeleton** (code written; build pending local JDK/Android SDK): 9-module Gradle project, `:core:model` + `:core:common` implemented with unit tests
3. **Phase 2 - Data layer** (code written; build pending): `:core:domain` port + use cases, `:core:database` Room schema, `:core:data` repository
4. **Phase 3 - UI layer** (code written; build pending): `:core:designsystem` theme, `:feature:topics` + `:feature:topicdetail` with ViewModel/StateFlow UDF and JVM tests
5. **Phase 4 - App shell** (code written; build pending): `:app` manual DI container, Compose navigation, `MainActivity`
6. **Phase 5 - Maintainability test** (done): Gradle wrapper, GitHub Actions CI, `:core:testing` shared fake, search end-to-end inside domain/data/database/topics, architecture guard script (`scripts/check_architecture.py`)
7. **Phase 6 - Extend**: add a second data source / more features without cross-module edits

## Note
This is a study repository. All implementation code is written by me.
No source code from the referenced repositories is copied.
All content (code, docs, commit messages) is in English only.
Each phase ends with a short "why is it designed this way" note in the docs.

## License
All rights reserved for now. The license will be decided as the project evolves.
Feedback, issues and discussions are welcome.
For permission to use, please open an issue or contact me.
