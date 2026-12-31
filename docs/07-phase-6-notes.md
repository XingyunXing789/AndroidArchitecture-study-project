# Phase 6 Notes: Hardening the Core Contracts

Phase 5 fixed what was missing. This phase fixes what was *weak* in what
already existed. Three gaps were left in the Phase 5 backlog (error taxonomy,
string resources, note timestamp); this phase closes them, adds delete, makes
the build verifiable on a local machine, and turns "copy lives in resources"
into an enforced rule.

## 0. First: the build was red

The Phase 5 push (`8b395b2`) failed in CI at "Run unit tests". Two real bugs
were hiding behind it:

| Bug | Where | Why it compiled on paper but failed |
| --- | --- | --- |
| `uiState.collect()` resolved to `StateFlow.collect(collector)` | both ViewModel tests | `StateFlow` has a member `collect(FlowCollector)`; the no-arg `collect()` is an *extension* that must be imported. `collect { }` needs no import. |
| `:app` could not see `RoomDatabase` | `:core:database` build file | `StudyDatabase` exposes `RoomDatabase` as a supertype, but `room-runtime` was `implementation`. Consumers of a public supertype need it on their compile classpath, so it became `api`. |

Fix commit `bd7fa90`. CI then passed, and the project was reproduced locally
(JDK 17 + Android SDK 35 + Gradle 8.10.2) so every later change in this phase
was compiled and tested before pushing: 41 JVM tests and `:app:assembleDebug`
(9.3 MB debug APK) succeeded on the development machine.

## 1. Audit: what was still weak after Phase 5

| # | Gap | Evidence before | Risk |
| --- | --- | --- | --- |
| 1 | Errors were exception text | `Result.Error(Throwable)`, UI showed `throwable.message ?: "Something went wrong"` | UI copy coupled to exception wording; untestable; no localization |
| 2 | No error taxonomy | `IllegalArgumentException`, `error("Topic ... does not exist")` scattered | callers cannot tell "bad input" from "storage broken" without parsing text |
| 3 | Copy hardcoded in composables | `Text("Add topic")`, `Text("Notes (${notes.size})")` | no single source of copy; R7 could not exist |
| 4 | Note write left list stale | `addNote` inserted into `notes` only | topic list ordered by `updated_at` did not move after a note |
| 5 | Note write not atomic | insert and (future) parent update were separate calls | a crash between them could leave an orphan note |
| 6 | Delete was impossible | `TopicDao.delete` was removed in Phase 5 as dead code | cascade FK configured but unused |
| 7 | Schema not exported | `exportSchema = false` | no snapshot to diff or migration-test against |
| 8 | ViewModel knew a navigation trick | none, but delete would tempt a callback | UDF says navigation is a reaction to state |

## 2. What changed

### 2.1 Error taxonomy (`AppError`) instead of exception text

New sealed hierarchy in `:core:model` (`AppError`):

```
AppError
├── Validation            input rejected before storage
│   ├── TitleBlank
│   └── NoteBlank
├── TopicNotFound(topicId) write targeted a missing topic
└── Storage               SQLite / disk / unknown persistence failure
```

- `Result.Error` now carries `AppError`, not `Throwable`
  (`:core:common` exposes `:core:model` via `api` because `AppError` is in
  `Result`'s public signature).
- Use cases return `Result.Error(AppError.Validation.TitleBlank/NoteBlank)`
  before touching the repository.
- `OfflineFirstTopicRepository.ioResult` is the single catch site:
  `CancellationException` is rethrown; a private `TopicNotFoundException`
  (control flow from "0 rows updated/deleted") becomes `TopicNotFound`;
  anything else becomes `Storage`. Entities and exceptions never leave.
- `FakeTopicRepository` mirrors the same values, so use case and ViewModel
  tests assert exact reasons (`assertEquals(Result.Error(AppError.TopicNotFound(99L)), result)`).

Why values and not exceptions: failure is part of the API, the compiler
exhaustively checks every `when`, and tests stop matching on English text.

### 2.2 `UiText`: ViewModels report *which* message, not the String

`:core:designsystem` gains `text/UiText.kt`:

- `UiText.Resource(id, args)` — a string resource, localizable, testable by id
- `UiText.Plain(value)` — already-final text
- `@Composable fun UiText.asString()` — the only place a resource is read

Each feature owns `ErrorText.kt`: an exhaustive `AppError.toUiText()` mapping
to its own `R.string.error_*`. ViewModels never touch `Context` or resources;
they put `UiText` into `UiState.errorMessage`, and the screen resolves it once
in composition (`val errorText = state.errorMessage?.asString()`) before the
`LaunchedEffect` shows the snackbar. A new `AppError` case breaks both mappers
at compile time instead of falling into a generic branch.

### 2.3 All screen copy moved into `strings.xml`

New `strings.xml` in `:feature:topics`, `:feature:topicdetail` and `:app`
(`app_name`; the manifest label now references it). Every visible literal in
composables was replaced with `stringResource(...)`; the notes counter uses a
format argument (`Notes (%1$d)`).

Enforced by a new guard rule **R7-string-resources**: `scripts/check_architecture.py`
scans `src/main/kotlin` of `:feature:*` and `:app` for `Text("...")` /
`Text(text = "...")` and fails if any remains.

### 2.4 Atomic note write that bumps the topic timestamp

- `TopicDao.touch(id, updatedAtMillis): Int` updates only `updated_at_millis`
  and returns the row count.
- `TopicDao.deleteById(id): Int` deletes a topic; notes go with it through
  `ON DELETE CASCADE`.
- New `TransactionRunner` interface in `:core:common`; Room implementation
  `RoomTransactionRunner` (using `withTransaction`) lives in `:core:database`.
  `:core:data` depends on the interface only, so the R5 rule ("Room imports
  only in `:core:database`") stays intact.
- `OfflineFirstTopicRepository.addNote` now runs, inside one transaction:
  1. `touch(topicId, now)` — 0 rows means the topic is missing →
     `TopicNotFound`, and the note is never inserted;
  2. `noteDao.insert(note)`.

The touch doubles as the existence check, so no extra `SELECT` is needed.
Consequence: writing a note makes its topic the most recently updated one.

### 2.5 Delete flow (port → use case → ViewModel → UI)

| Layer | Change |
| --- | --- |
| Port | `TopicRepository.deleteTopic(topicId): Result<Unit>` |
| DAO | `TopicDao.deleteById(id): Int`; cascade removes notes |
| Repository | 0 rows deleted → `TopicNotFound` |
| Domain | `DeleteTopicUseCase` |
| ViewModel | `onDelete()`; success sets `TopicDetailUiState.isDeleted = true` |
| UI | "Delete" action in the top bar opens a confirmation `AlertDialog`; the route runs `LaunchedEffect(state.isDeleted) { if (it) onBack() }` |
| DI | `AppContainer.deleteTopicUseCase`, `AppViewModelFactory.topicDetail(...)` |

Navigation stays out of the ViewModel: the ViewModel flips a flag, the route
reacts to state. The dialog's visibility is local UI state (`remember`), since
nothing outside the composable needs it.

### 2.6 Schema export

`:core:database` now sets `exportSchema = true` and passes
`room.schemaLocation = core/database/schemas` to KSP. The generated
`core/database/schemas/com.xingyun.studytracker.core.database.StudyDatabase/1.json`
is committed. Version is still 1 (no table change this phase); the snapshot is
the baseline that any future migration test will open and migrate from.

## 3. Verification

Run on the development machine (JDK 17, Android SDK 35) and in CI:

```
python scripts/check_architecture.py         # 7 rules, 0 violations
./gradlew :core:model:test :core:common:test :core:domain:test \
  :core:data:testDebugUnitTest \
  :feature:topics:testDebugUnitTest :feature:topicdetail:testDebugUnitTest
./gradlew :app:assembleDebug
```

- 41 JVM tests, 0 failures (up from 31): new tests cover `AppError` mapping in
  use cases, `TopicNotFound` and blank-input cases in the repository, timestamp
  bump + no orphan note, delete success/missing, `UiText.Resource` assertions
  in both ViewModels, and `onDelete` state transitions.
- R7 was verified in both directions: it passes now, and temporarily putting
  `Text("x")` back into a feature composable makes it fail.

## 4. Backlog (next)

- **Compose UI tests**: rendering (delete dialog, snackbar text, empty states)
  is still only covered indirectly through state tests. Needs Robolectric or an
  instrumented device; that is a tooling decision, not a code gap.
- **Migration test**: schema `1.json` exists; add a real v2 + `MigrationTestHelper`
  when the first schema change arrives.
- **Second data source**: exercise the port/adapter seam with something other
  than Room (e.g. in-memory or remote fake) to keep the dependency rule honest.
- **Search wildcard escaping**: `%` and `_` typed by the user act as SQL LIKE
  wildcards; documented in `TopicDao`, not yet escaped.
