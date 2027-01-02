# 02 - Architecture Blueprint (independently implemented from public references)

> This is OUR design, inspired by the reference analysis (doc 01) but deliberately simpler.
> Rule of thumb: start with the smallest system that obeys the dependency rules, grow it
> only when we feel real pain.

## 1. Domain: what our app does

A small **"Study Tracker"** app (we invent our own product instead of cloning a news app):

- Browse a list of study topics
- Mark a topic as "in progress" or "done"
- Add notes to a topic
- All data works offline first

Small on purpose: the domain must stay trivial so ALL our attention goes to architecture.

## 2. Module map

```
:app                    -> entry: MainActivity, navigation, wiring
:feature:topics         -> screen: topic list (ViewModel + Compose UI)
:feature:topicdetail    -> screen: one topic + notes (ViewModel + Compose UI)
:core:designsystem      -> shared Compose components, theme
:core:domain            -> use cases (TopicUseCase, MarkDoneUseCase, ...)
:core:data              -> repositories (single source of truth facade)
:core:database          -> Room: entities, DAOs
:core:model             -> pure Kotlin domain models (no Android imports)
:core:common            -> dispatchers, Result<T>, helpers
```

9 modules. The reference has ~20; we merge `core:ui` into `designsystem`, skip
network/sync/analytics in phase 1-4 (offline-only app), add them in a later phase.

## 3. Module contracts (design-first: nothing is coded before this is agreed)

Each module below states **Responsibility / Inputs / Outputs / Invariants**.

### :core:model
- **Responsibility:** define the vocabulary of the domain: `Topic`, `StudyStatus`, `Note`.
- **Inputs:** none (leaf module).
- **Outputs:** immutable data classes + enums, consumed by every layer above.
- **Invariants:** pure Kotlin, ZERO Android/framework imports. Compiles without Android.

### :core:common
- **Responsibility:** cross-cutting primitives: `Result<T>` wrapper, dispatcher providers.
- **Invariants:** no domain knowledge, no UI, no I/O.

### :core:database
- **Responsibility:** persist entities; own the Room schema.
- **Inputs:** entity objects (its own `TopicEntity`, `NoteEntity`), queries.
- **Outputs:** `Flow<List<TopicEntity>>`, insert/update/delete operations.
- **Invariants:** entities NEVER leave this module; mappers convert entity -> domain model
  at the boundary. Knows nothing about repositories or UI.

### :core:data
- **Responsibility:** repositories = the single source of truth; the ONLY door to data.
  Implements the port interface `TopicRepository` declared in `:core:domain`.
- **Inputs:** calls from domain/feature layer (by interface).
- **Outputs:** `Flow<List<Topic>>`, suspend mutations, domain models only.
- **Invariants:** features and use cases never touch DAO or entities directly.
  Swapping Room for a file store would only change this module.

### :core:domain
- **Responsibility:** use cases: reusable business operations (`GetTopicsUseCase`,
  `MarkTopicDoneUseCase`), and the repository **port** `TopicRepository` that the
  data layer implements (dependency inversion: domain never imports Room).
- **Inputs:** repository interfaces.
- **Outputs:** `Flow<UiState-ish domain result>` / suspend functions.
- **Invariants:** no Compose, no Room, no Android UI imports. Thin orchestration only.

### :core:designsystem
- **Responsibility:** theme + reusable composables (buttons, list items, input fields).
- **Invariants:** stateless where possible, no business logic, no data module import.

### :feature:topics / :feature:topicdetail
- **Responsibility:** one screen each. ViewModel exposes ONE state `StateFlow<UiState>`;
  UI events go up as sealed interface events.
- **Inputs:** use cases (or repositories directly for simple reads, as NIA allows).
- **Outputs:** Compose screens; no database/DAO imports ever.
- **Invariants:** UDF - state flows down, events flow up, no state mutation from the composable.

### :app
- **Responsibility:** glue: navigation graph, manual DI container (constructor injection),
  single Activity.
- **Invariants:** contains no business logic; smallest possible module.

## 4. Dependency rules (the law of this repo)

1. Arrows point DOWNWARD only:
   `app -> feature -> domain -> data -> database/model/common`, `feature -> designsystem`
2. `:core:model` and `:core:common` depend on NOTHING app-specific.
3. A feature module MUST NOT import another feature module.
4. Only `:core:data` and `:core:database` know persistence exists.
5. The repository **port** (`TopicRepository`) lives in `:core:domain`; the Room
   **adapter** (`OfflineFirstTopicRepository`) in `:core:data` implements it.
6. Any PR violating a rule is rejected at review time, even if the code "works".

## 5. Data flow (offline-first, same idea as the reference)

```
UI (Compose) --event--> ViewModel --call--> UseCase/Repository
Repository <--> Room DAO (Flow) --domain models--> ViewModel state (StateFlow)
ViewModel state --state--> UI recompose
```

No direct UI -> DAO access. Ever. One source of truth: the database.

## 6. Milestones (each = one reviewable step)

| # | Milestone | Done when |
| - | --------- | --------- |
| 0 | Blueprint agreed (this doc) | user confirms module contracts |
| 1 | Gradle skeleton, all 9 modules compile empty | `./gradlew build` green |
| 2 | `:core:model` + `:core:common` implemented | pure Kotlin tests pass |
| 3 | `:core:database` + `:core:data` | repository Flow test passes with in-memory Room |
| 4 | `:core:designsystem` + `:feature:topics` | list screen shows topics from DB |
| 5 | `:app` navigation + `:feature:topicdetail` | full user journey works |
| 6 | Maintainability test: add "search" touching ONLY feature + domain | merge with no cross-module edits |

## 7. Learning checkpoints (answer before coding each module)

Before implementing any module, write down in one comment block:
1. What does this module own that no other module may own?
2. What are its inputs and outputs (types, not implementations)?
3. What invariant would I break if I "just quickly" put this logic elsewhere?

If you cannot answer 1-3 for a module, you are not ready to code it. That is the skill
this project trains.
