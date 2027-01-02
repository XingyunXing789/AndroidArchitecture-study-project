# Android Architecture Study Project

[![CI](https://github.com/XingyunXing789/AndroidArchitecture-study-project/actions/workflows/ci.yml/badge.svg)](https://github.com/XingyunXing789/AndroidArchitecture-study-project/actions/workflows/ci.yml)

## What this is
A personal learning project for modern Android architecture.
Goal: independently design and implement the key ideas of Clean Architecture,
modularization, Jetpack Compose and unidirectional data flow (UDF) in a real
app-like structure, by studying public architecture descriptions, papers and
documentation. All code is written from scratch; no upstream source code was
copied. This is an unofficial project with no affiliation to any referenced
upstream project.

## Repositories

| Platform | Repository | Language | Notes |
|---|---|---|---|
| GitHub (English) | https://github.com/XingyunXing789/AndroidArchitecture-study-project | English | this repository |
| Gitee (Chinese) | https://gitee.com/felix-luckdev/AndroidArchitecture-study-project | Chinese | independently maintained edition, not a mirror |

The two repositories are maintained independently with separate commit histories and pushed separately. Content is not automatically synced.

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
and implement them independently with our own code.

## Documentation
| Doc | Content |
| --- | --- |
| [docs/01-reference-analysis.md](docs/01-reference-analysis.md) | Analysis of the reference app: what it is, features, module responsibilities |
| [docs/02-architecture-blueprint.md](docs/02-architecture-blueprint.md) | Our own architecture blueprint: module map, dependency rules, data flow, milestones |
| [docs/03-phase-1-notes.md](docs/03-phase-1-notes.md) | Phase 1 notes: Gradle skeleton, `:core:model`, `:core:common`, how to verify |
| [docs/04-phase-2-notes.md](docs/04-phase-2-notes.md) | Phase 2 notes: Room entities/DAOs, repository port + adapter, use cases, ER model |
| [docs/05-phase-3-notes.md](docs/05-phase-3-notes.md) | Phase 3 & 4 notes: Compose UI, ViewModel + StateFlow UDF, manual DI, navigation |
| [docs/06-phase-5-notes.md](docs/06-phase-5-notes.md) | Phase 5 notes: audit findings, search feature, `:core:testing`, CI, architecture guard |
| [docs/07-phase-6-notes.md](docs/07-phase-6-notes.md) | Phase 6 notes: error taxonomy, `UiText` + string resources, atomic note writes, delete flow, schema export, R7 guard |
| [docs/08-phase-7-notes.md](docs/08-phase-7-notes.md) | Phase 7 notes: wildcard-safe search (`LikeEscape` + `ESCAPE '\'`), schema contract test over the exported snapshot, CI coverage for `:core:database` |
| [docs/09-phase-8-notes.md](docs/09-phase-8-notes.md) | Phase 8 notes: solo-team workflow (issues, feature branch, PR self-review, merge, release), topic editing |

## Roadmap
1. **Phase 0 - Blueprint** (done): architecture docs, module contracts, dependency rules
2. **Phase 1 - Skeleton** (done): 10-module Gradle project, `:core:model` + `:core:common` implemented with unit tests
3. **Phase 2 - Data layer** (done): `:core:domain` port + use cases, `:core:database` Room schema, `:core:data` repository
4. **Phase 3 - UI layer** (done): `:core:designsystem` theme, `:feature:topics` + `:feature:topicdetail` with ViewModel/StateFlow UDF and JVM tests
5. **Phase 4 - App shell** (done): `:app` manual DI container, Compose navigation, `MainActivity`
6. **Phase 5 - Maintainability test** (done): Gradle wrapper, GitHub Actions CI, `:core:testing` shared fake, search end-to-end inside domain/data/database/topics, architecture guard script (`scripts/check_architecture.py`)
7. **Phase 6 - Hardening** (done): typed `AppError` + `UiText`, all copy in `strings.xml` (guard rule R7), atomic note write that bumps the topic timestamp, delete flow, exported Room schema; CI green, 41 tests, debug APK built
8. **Phase 7 - Correctness** (done): LIKE wildcard escaping (`LikeEscape` in `:core:database` + `ESCAPE '\'`), schema contract test pinning the exported v1 snapshot, CI runs `:core:database` tests; 51 tests, guard PASS
9. **Phase 8 - Workflow + Edit feature** (done): solo-team workflow (7 real issues, PR template with self-review checklist, feature branch + CI-gated PR #8, GitHub Release v0.1.0 with APK), topic editing end-to-end; 60 tests
10. **Phase 9 - Extend**: migration test v1 -> v2, Compose UI tests, second data source behind the port

## Note
This is a study repository. All implementation code is written by me.
No source code from the referenced repositories is copied.
All content (code, docs, commit messages) is in English only.
Each phase ends with a short "why is it designed this way" note in the docs.

## License

This repository is **source-available, non-commercial** software, licensed under
the [PolyForm Noncommercial License 1.0.0](LICENSE).

- You may read, study, modify and share the code for **non-commercial purposes**
  (personal learning, teaching, research, hobby projects).
- **Commercial use is not permitted** without a separate written commercial
  license from the author.
- Commercial-specific development (enterprise backends, SSO, billing,
  paid features) is **not carried out in this public repository**; any such
  core lives outside it and is not published here.
- Any older commits that were published under a different license (for
  example MIT) remain under that original license as historical fact; no
  history is rewritten. The current license applies from the commit that
  introduced it onward.
- This is not an OSI-approved open-source license; please describe it as
  "source-available, non-commercial", not "open source".

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). In short: **the core commercial
paths** — the `core/` module contracts, the app architecture and the
feature module boundaries — take **no external pull requests**; file issues
and ideas instead. Documentation, tests and example polish are welcome as
pull requests, and accepted contributions carry a lightweight CLA statement
so they can travel with a future closed-source or dual-licensed edition
without copyright disputes.

## Deployment notes

This is an Android **application**, not a server: there is no backend to
deploy and no server-side data directory. Build and run it locally:

```bash
./gradlew :app:assembleDebug     # debug APK in app/build/outputs/apk/
./gradlew test                   # JVM unit tests
```

Install the debug APK on a device or emulator with Android Studio or
`adb install`. Machine-specific paths (Android SDK location) live in
`local.properties`, which is gitignored on purpose — every developer
generates their own. The app stores its data in the device's private
storage only; there is nothing on any server to back up.
